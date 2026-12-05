package com.anjunar.scalaee.property.pilots.orm

import scala.collection.immutable.VectorMap
import scala.collection.mutable

import com.anjunar.scalaee.property.*
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.{ClassDescriptor, Reflection, Type, TypeToken}

/** The scalar dirty-tracking strategies of 14.3, chosen by the ORM. */
enum Strategy:
  /** `onInvalidate` per column: learns that a column was written; compares with the loaded snapshot at flush. */
  case Invalidation
  /** `onChange` per column: learns the first old value; an `UPDATE` checks the column against it (optimistic). */
  case Change
  /** No registration: compares every column with the loaded snapshot at flush. */
  case Snapshot

/** The ORM pilot (phase 4 (c); sections 14.2 to 14.5): a persistence context over the pilots' model that hydrates
  * entities through the resolution engine, tracks scalar columns with one of the strategies of 14.3, tracks
  * collections from their changes (14.4), flushes statements, and refreshes a managed entity with `skipPending()` on
  * the tracking subscriptions of the properties the refresh writes, and of no other (14.2, Q-P46). An entity is a described class with an `id`; a list of entities is an owned one-to-many relation (orphans are
  * deleted); a list of values is an ordered element collection, a set and a map are element collections. Statements are
  * text, in the order of management and of Reflection's members, so that every platform prints the same.
  *
  * `flagRefresh` switches the refresh to the flag idiom of `scalajs-ui`, to show where it fails under queued delivery
  * (8.5, 10.4).
  */
final class PersistenceContext(resolver: PropertyResolver, val strategy: Strategy, flagRefresh: Boolean = false):
  private val contextSubscriptions = Subscriptions()
  private val managed              = mutable.ArrayBuffer.empty[Managed]
  private var refreshing           = false

  // ---- mapping ----------------------------------------------------------------------------------------------------

  private def isColumn(t: Type): Boolean = t match
    case Type.Class(sym) =>
      Set("java/lang/String#", "scala/Predef.String#", "scala/Int#", "scala/Long#", "scala/Boolean#").contains(sym.value)
    case Type.Applied(Type.Class(sym), Seq(arg)) => sym.value == "scala/Option#" && isColumn(arg)
    case _                                       => false

  private def entityClass(t: Type): Option[ClassDescriptor[Any]] = t match
    case Type.Class(sym) =>
      Reflection.registry.bySymbol(sym).map(_.asInstanceOf[ClassDescriptor[Any]]).filter(d => resolver.resolve(d).property("id").isDefined)
    case _ => None

  /** A value as a statement shows it. */
  def show(v: Any): String = v match
    case null       => "NULL"
    case None       => "NULL"
    case Some(x)    => show(x)
    case s: String  => s"'$s'"
    case e if find(e).isDefined => find(e).get.ref
    case other      => String.valueOf(other)

  private def find(entity: Any): Option[Managed] = managed.find(_.entity.asInstanceOf[AnyRef] eq entity.asInstanceOf[AnyRef])

  // ---- a managed entity -------------------------------------------------------------------------------------------

  private final class Managed(val entity: Any, val model: PropertyModel[Any]):
    val table: String = model.descriptor.name.toLowerCase
    val columns: Seq[LogicalProperty.Scalar[Any]] = model.properties.collect {
      case s: LogicalProperty.Scalar[Any] if s.isWritable && isColumn(s.valueType) => s
    }
    val collections: Seq[LogicalProperty[Any]] = model.properties.filter {
      case p: LogicalProperty.ListOf[Any] => p.isWritable
      case p: LogicalProperty.SetOf[Any]  => p.isWritable
      case p: LogicalProperty.MapOf[Any]  => p.isWritable
      case _                              => false
    }
    val subscriptions = Subscriptions()
    /** The tracking subscription of each column and collection: a refresh skips only those of what it writes (Q-P46). */
    val tracker = mutable.LinkedHashMap.empty[String, Subscription]

    def track(name: String, subscription: Subscription): Unit =
      tracker(name) = subscription
      subscriptions += subscription

    def ref: String = s"$table#${model.property("id").get.asInstanceOf[LogicalProperty.Scalar[Any]].get(entity)}"

    // what was loaded (or last flushed)
    var snapshot: Map[String, Any]    = Map.empty
    var loaded: Map[String, Any]      = Map.empty // Vector for lists and sets, VectorMap for maps
    // what the listeners learned
    val written     = mutable.LinkedHashSet.empty[String]     // Invalidation: columns and collections written
    val firstOld    = mutable.LinkedHashMap.empty[String, Any] // Change: first old value per column
    val inserted    = mutable.LinkedHashMap.empty[String, mutable.LinkedHashSet[Any]] // Change: net, from the steps
    val removed     = mutable.LinkedHashMap.empty[String, mutable.LinkedHashSet[Any]]
    val touchedKeys = mutable.LinkedHashMap.empty[String, mutable.LinkedHashSet[Any]]

    def current(p: LogicalProperty[Any]): Any = p match
      case l: LogicalProperty.ListOf[Any] => l.instance(entity).snapshot
      case s: LogicalProperty.SetOf[Any]  => s.instance(entity).snapshot
      case m: LogicalProperty.MapOf[Any]  => m.instance(entity).snapshot
      case s: LogicalProperty.Scalar[Any] => s.get(entity)
      case p: LogicalProperty.Plain[Any]  => p.get(entity)

    def resetTracking(): Unit =
      snapshot = columns.map(c => c.name -> c.get(entity)).toMap
      loaded = collections.map(p => p.name -> current(p)).toMap
      written.clear(); firstOld.clear(); inserted.clear(); removed.clear(); touchedKeys.clear()

    /** Forgets what the tracking knows of the columns `names` only: their loaded values are the current ones. */
    def resetTracking(names: Iterable[String]): Unit =
      for c <- columns if names.exists(_ == c.name) do
        snapshot = snapshot.updated(c.name, c.get(entity))
        written -= c.name
        firstOld -= c.name

    /** What the listeners learned so far, for the pilot's log. */
    def learned: String = strategy match
      case Strategy.Invalidation => s"written ${written.mkString("[", ", ", "]")}"
      case Strategy.Change       =>
        s"first old ${firstOld.map((k, v) => s"$k=${show(v)}").mkString("[", ", ", "]")}" +
          (if inserted.isEmpty && removed.isEmpty && touchedKeys.isEmpty then ""
           else s", steps on ${(inserted.keySet ++ removed.keySet ++ touchedKeys.keySet).mkString("[", ", ", "]")}")
      case Strategy.Snapshot     => "nothing (no listeners)"

  private def tracking: Boolean = !(flagRefresh && refreshing)

  private def register(m: Managed): Unit =
    strategy match
      case Strategy.Snapshot => ()
      case Strategy.Invalidation =>
        for p <- (m.columns: Seq[LogicalProperty[Any]]) ++ m.collections do
          val observable: Observable = p match
            case s: LogicalProperty.Scalar[Any] => s.instance(m.entity)
            case l: LogicalProperty.ListOf[Any] => l.instance(m.entity)
            case s: LogicalProperty.SetOf[Any]  => s.instance(m.entity)
            case x: LogicalProperty.MapOf[Any]  => x.instance(m.entity)
            case _: LogicalProperty.Plain[Any]  => throw new IllegalStateException(p.name)
          m.track(p.name, observable.onInvalidate(() => if tracking then m.written += p.name))
      case Strategy.Change =>
        for c <- m.columns do
          m.track(c.name, c.instance(m.entity).onChange { (before, _) =>
            if tracking && !m.firstOld.contains(c.name) then m.firstOld(c.name) = before
          })
        for p <- m.collections do
          m.track(p.name, p match
            case l: LogicalProperty.ListOf[Any] =>
              l.instance(m.entity).onChange { change =>
                if tracking then net(m, l.name, change.netInserted, change.netRemoved)
              }
            case s: LogicalProperty.SetOf[Any] =>
              s.instance(m.entity).onChange { change =>
                if tracking then net(m, s.name, change.added, change.removed)
              }
            case x: LogicalProperty.MapOf[Any] =>
              x.instance(m.entity).onChange { change =>
                if tracking then
                  val keys = m.touchedKeys.getOrElseUpdate(x.name, mutable.LinkedHashSet.empty)
                  for step <- change.steps do
                    step match
                      case MapStep.Added(k, _)       => keys += k
                      case MapStep.Removed(k, _)     => keys += k
                      case MapStep.Replaced(k, _, _) => keys += k
              }
            case _ => Subscription.empty
          )
    contextSubscriptions += m.subscriptions

  /** Net insertions and removals across deliveries: an element inserted and removed again is neither (14.4). */
  private def net(m: Managed, name: String, ins: Iterable[Any], rem: Iterable[Any]): Unit =
    val i = m.inserted.getOrElseUpdate(name, mutable.LinkedHashSet.empty)
    val r = m.removed.getOrElseUpdate(name, mutable.LinkedHashSet.empty)
    for e <- rem do if i.contains(e) then i -= e else r += e
    for e <- ins do if r.contains(e) then r -= e else i += e

  // ---- the persistence context's API --------------------------------------------------------------------------------

  /** A new entity hydrated from a row through the engine (14.2): it has no listeners, so the writes notify nobody. */
  def hydrate[T](row: (String, Any)*)(using token: TypeToken[T]): T =
    val d      = Reflection.of[T].asInstanceOf[ClassDescriptor[Any]]
    val entity = d.primaryConstructor.get.newInstance()
    write(resolver.resolve(d), entity, row)
    entity.asInstanceOf[T]

  private def write(model: PropertyModel[Any], entity: Any, row: Seq[(String, Any)]): Unit =
    for (column, value) <- row do
      model.property(column).get.asInstanceOf[LogicalProperty.Scalar[Any]].writable(entity).get.set(value)

  /** Manages `entity` and, recursively, the entities in its one-to-many relations; the listeners are registered after
    * hydration (14.2), and closed when the entity is detached or the context closes (14.5).
    */
  def manage(entity: Any): Unit =
    if find(entity).isEmpty then
      val d = Reflection.registry.bySymbol(classSymbol(entity)).get.asInstanceOf[ClassDescriptor[Any]]
      val m = new Managed(entity, resolver.resolve(d))
      managed += m
      m.resetTracking()
      register(m)
      for case l: LogicalProperty.ListOf[Any] <- m.collections if entityClass(l.elementType).isDefined do
        l.instance(entity).iterator.foreach(manage)

  // The pilot's entities are its model's classes; their symbol is found from the run-time class through the registry.
  private def classSymbol(entity: Any) =
    Reflection.registry.find(entity.getClass.getName).get.id

  /** The statements a flush would send, in the order of management; afterwards the loaded state is the current one,
    * inserted entities are managed and deleted ones detached.
    */
  def flush(): Vector[String] =
    val out     = Vector.newBuilder[String]
    val added   = mutable.ArrayBuffer.empty[Any]
    val deleted = mutable.ArrayBuffer.empty[Any]
    for m <- managed.toVector do
      for c <- m.columns do
        val now = c.get(m.entity)
        strategy match
          case Strategy.Change =>
            m.firstOld.get(c.name).foreach { old =>
              if old != now then out += s"UPDATE ${m.ref} SET ${c.name}=${show(now)} WHERE ${c.name}=${show(old)}"
            }
          case _ =>
            val old = m.snapshot(c.name)
            val considered = strategy == Strategy.Snapshot || m.written.contains(c.name)
            if considered && old != now then out += s"UPDATE ${m.ref} SET ${c.name}=${show(now)} WHERE ${c.name}=${show(old)}"
      for p <- m.collections do out ++= collectionStatements(m, p, added, deleted)
    for e <- deleted do find(e).foreach(detach)
    for m <- managed do m.resetTracking()
    for e <- added do manage(e)
    out.result()

  private def collectionStatements(m: Managed, p: LogicalProperty[Any], added: mutable.ArrayBuffer[Any],
      deleted: mutable.ArrayBuffer[Any]): Vector[String] =
    val before = m.loaded(p.name)
    val after  = m.current(p)
    val known = strategy match
      case Strategy.Snapshot     => true
      case Strategy.Invalidation => m.written.contains(p.name)
      case Strategy.Change       => m.inserted.contains(p.name) || m.removed.contains(p.name) || m.touchedKeys.contains(p.name)
    if !known then Vector.empty
    else
      val at = s"${m.ref}.${p.name}"
      p match
        case l: LogicalProperty.ListOf[Any] if entityClass(l.elementType).isDefined =>
          val b = before.asInstanceOf[Vector[Any]]
          val a = after.asInstanceOf[Vector[Any]]
          // Removed and inserted entities: from the steps for the change strategy (netRemoved, netInserted), from the
          // loaded list for the others; the pilot checks that both agree.
          val (ins, rem) = strategy match
            case Strategy.Change =>
              (a.filter(e => m.inserted.get(p.name).exists(_.contains(e))), b.filter(e => m.removed.get(p.name).exists(_.contains(e))))
            case _ => (a.filterNot(e => b.exists(_.asInstanceOf[AnyRef] eq e.asInstanceOf[AnyRef])),
                       b.filterNot(e => a.exists(_.asInstanceOf[AnyRef] eq e.asInstanceOf[AnyRef])))
          val out = Vector.newBuilder[String]
          for e <- rem do
            out += s"DELETE ${find(e).map(_.ref).getOrElse(show(e))} FROM $at (orphan)"
            deleted += e
          for e <- ins do
            val em   = new Managed(e, resolver.resolve(entityClass(l.elementType).get))
            val cols = em.columns.filterNot(_.name == "id").map(c => s"${c.name}=${show(c.get(e))}").mkString(", ")
            out += s"INSERT ${em.ref} ($cols) INTO $at AT ${a.indexWhere(_.asInstanceOf[AnyRef] eq e.asInstanceOf[AnyRef])}"
            added += e
          // The position column of every kept entity whose index changed.
          for (e, i) <- a.zipWithIndex if !ins.contains(e) do
            if b.indexWhere(_.asInstanceOf[AnyRef] eq e.asInstanceOf[AnyRef]) != i then
              out += s"MOVE ${find(e).get.ref} IN $at TO $i"
          out.result()
        case _: LogicalProperty.ListOf[Any] =>
          if before == after then Vector.empty else Vector(s"SET $at = ${after.asInstanceOf[Vector[Any]].map(show).mkString("[", ", ", "]")}")
        case _: LogicalProperty.SetOf[Any] =>
          val b = before.asInstanceOf[Vector[Any]]
          val a = after.asInstanceOf[Vector[Any]]
          val (ins, rem) = strategy match
            case Strategy.Change =>
              (a.filter(e => m.inserted.get(p.name).exists(_.contains(e))), b.filter(e => m.removed.get(p.name).exists(_.contains(e))))
            case _ => (a.filterNot(b.contains), b.filterNot(a.contains))
          rem.map(e => s"REMOVE ${show(e)} FROM $at") ++ ins.map(e => s"ADD ${show(e)} TO $at")
        case _: LogicalProperty.MapOf[Any] =>
          val b = before.asInstanceOf[VectorMap[Any, Any]]
          val a = after.asInstanceOf[VectorMap[Any, Any]]
          val keys = strategy match
            case Strategy.Change => m.touchedKeys.get(p.name).map(_.toVector).getOrElse(Vector.empty)
            case _               => (b.keys ++ a.keys).toVector.distinct
          keys.flatMap { k =>
            (b.get(k), a.get(k)) match
              case (Some(_), None)                => Some(s"REMOVE $at[${show(k)}]")
              case (None, Some(v))                => Some(s"PUT $at[${show(k)}] = ${show(v)}")
              case (Some(o), Some(v)) if o != v   => Some(s"PUT $at[${show(k)}] = ${show(v)}")
              case _                              => None
          }
        case _ => Vector.empty

  /** Reloads the columns of `row` of `entity` while a UI may observe it (14.2): the UI sees the new values; the tracker
    * must not record them. The writes run in a batch, and the tracking subscriptions of the columns written skip what is
    * pending, still inside it; what the tracker knows of those columns is reset. The tracking of every other column and
    * collection is left alone, so their unflushed local changes are still flushed (Q-P46). With `flagRefresh` the pilot
    * uses the flag idiom instead, which fails when the refresh runs inside a batch or a listener: the tracker's listeners
    * run after the flag is cleared (8.5).
    */
  def refresh(entity: Any, row: (String, Any)*): Unit =
    val m       = find(entity).get
    val columns = row.map(_._1)
    if flagRefresh then
      refreshing = true
      try Property.batch { write(m.model, entity, row) }
      finally refreshing = false
    else
      Property.batch {
        write(m.model, entity, row)
        for c <- columns do m.tracker.get(c).foreach(_.skipPending())
      }
    m.resetTracking(columns)

  /** What each managed entity's listeners learned so far. */
  def learned: Vector[String] = managed.toVector.map(m => s"${m.ref}: ${m.learned}")

  /** Stops tracking `entity` (14.5). */
  private def detach(m: Managed): Unit =
    m.subscriptions.close()
    managed -= m

  def detach(entity: Any): Unit = find(entity).foreach(detach)

  def size: Int = managed.size

  /** Closes every tracking subscription of the context (14.5). */
  def close(): Unit =
    contextSubscriptions.close()
    managed.clear()

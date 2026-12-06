package com.anjunar.scalaee.property.policy.internal

import scala.collection.mutable

import com.anjunar.scalaee.property.path.{PathStep, PropertyPath}
import com.anjunar.scalaee.property.policy.*
import com.anjunar.scalaee.property.resolution.{LogicalProperty, PropertyModel, PropertyResolver}
import com.anjunar.scalaee.reflection.{ClassDescriptor, PropertyKind, Reflection, Type, TypeToken}

/** `Policy.build` (docs/policy/ARCHITECTURE.md 5.7): resolves every path, compiles the sections into a table per class
  * and checks. Every problem of one build is collected and reported together.
  */
private[policy] object Builder:

  /** One section, checked: its grants by property name and access, its default, its owner path. */
  private final class Section(val label: String, val descriptor: ClassDescriptor[?]):
    val reads                            = mutable.HashMap.empty[String, (Rule[?], String)]
    val writes                           = mutable.HashMap.empty[String, (Rule[?], String)]
    var default: DefaultGrant | Null     = null
    var owner: OwnerPath | Null          = null
    def name: String                     = descriptor.name

  def build(resolver: PropertyResolver, dsl: PolicyDsl[?, ?], references: ReferenceSupport,
            sections: Seq[TypeRules[?, ?]]): Compiled =
    val registry  = Reflection.registry
    val problems  = mutable.ArrayBuffer.empty[String]
    val bySymbol  = mutable.LinkedHashMap.empty[String, Section]
    val accepted  = mutable.ArrayBuffer.empty[(TypeRules[?, ?], Section)]

    def isReferenceType(t: Type): Boolean =
      (references ne ReferenceSupport.none) &&
        t.classSymbol.flatMap(registry.bySymbol).exists(references.isReference)

    def check(rules: TypeRules[?, ?], section: Section): Unit =
      val label = section.label
      val model = resolver.resolve(section.descriptor)

      def testsOf(rule: Rule[?], shown: String): Unit =
        Rule.leaves(rule).foreach {
          case t: Rule.Test[?, ?] =>
            val ok = t.entity.classSymbol.exists(s => section.descriptor.baseTypes.exists(_.classSymbol.contains(s)))
            if !ok then
              problems += s"$label: $shown: the rule ${t.label} is a test of ${t.entity.show}, and ${section.name} is not one (5.2)"
          case _ =>
        }

      for grant <- rules.grants do
        val operator = grant.kind match
          case GrantKind.Read   => "readable"
          case GrantKind.Write  => "writable"
          case GrantKind.Hidden => "hidden"
        val shown = s"$operator(${grant.path.render})"
        val property: Option[LogicalProperty[?]] =
          try
            val resolved = resolver.resolve(grant.path)
            if grant.path.steps.size != 1 then
              problems += s"$label: $shown names ${grant.path.steps.size} steps; a grant names one property of the " +
                "section's type, and the type of a nested object has rules of its own (5.3)"
              None
            else resolved.steps.head.property.flatMap(p => model.property(p.name))
          catch
            case e: RuntimeException =>
              problems += s"$label: $shown: the path does not resolve: ${e.getMessage}"
              None
        property.foreach { p =>
          if grant.kind == GrantKind.Write && !p.isWritable then
            problems += s"$label: $shown: ${section.name}.${p.name} cannot be written: ${p.reason}"
          testsOf(grant.rule, shown)
          def enter(slots: mutable.HashMap[String, (Rule[?], String)], access: String): Unit =
            slots.get(p.name) match
              case Some((_, previous)) =>
                problems += s"$label: two entries for ${access} ${section.name}.${p.name}, $previous and $shown; " +
                  "a contradiction is not settled by order (5.3)"
              case None => slots(p.name) = (grant.rule, shown)
          grant.kind match
            case GrantKind.Read   => enter(section.reads, "reading")
            case GrantKind.Write  => enter(section.writes, "writing")
            case GrantKind.Hidden => enter(section.reads, "reading"); enter(section.writes, "writing")
        }

      rules.defaults match
        case Nil =>
        case d :: rest =>
          if rest.nonEmpty then problems += s"$label: ${rest.size + 1} defaults; a type has one (5.3)"
          section.default = d
          d.read.foreach(r => testsOf(r, "default"))
          d.write.foreach(r => testsOf(r, "default"))

      rules.owners match
        case Nil =>
        case path :: rest =>
          if rest.nonEmpty then problems += s"$label: ${rest.size + 1} ownedBy; an object has one owner path (5.5)"
          val shown = s"ownedBy(${path.render})"
          try
            val resolved = resolver.resolve(path)
            var ok       = true
            // the first step that an owner path cannot pass is the one reported
            def fail(message: String): Null =
              if ok then problems += s"$label: $shown passes through $message; an owner path passes scalar holders, plain " +
                "members and Option only (5.5)"
              ok = false
              null
            // a member that computes its value may load or throw: a reference wrapper's `get` that is not declared (5.8)
            def stored(p: LogicalProperty[?], step: String): LogicalProperty[?] | Null =
              p.member.kind match
                case kind @ (PropertyKind.Def | PropertyKind.LazyVal | PropertyKind.JavaBean) =>
                  val how = kind match
                    case PropertyKind.Def     => "a def"
                    case PropertyKind.LazyVal => "a lazy val"
                    case _                    => "a Java bean getter"
                  if ok then problems += s"$label: $shown reads $step, $how, which computes its value; an owner path reads " +
                    "stored values only, and the step through a reference wrapper is declared by a ReferenceSupport (5.5, 5.8)"
                  ok = false
                  null
                case _ => p
            val steps = resolved.steps.map { rs =>
              rs.step match
                case PathStep.Member(name) =>
                  rs.property match
                    case Some(p: LogicalProperty.Scalar[?]) => if isDereference(rs.owner, name) then null else stored(p, s"${rs.owner.show}.$name")
                    case Some(p: LogicalProperty.Plain[?])  => if isDereference(rs.owner, name) then null else stored(p, s"${rs.owner.show}.$name")
                    case Some(p) => fail(s"the ${p.kindName} property ${rs.owner.show}.$name")
                    case None    => fail(s"${rs.owner.show}.$name, which is no logical property")
                case _ => fail("a collection")
            }
            if ok then section.owner = OwnerPath(path, steps.toArray[LogicalProperty[?] | Null])
          catch
            case e: RuntimeException => problems += s"$label: $shown: the path does not resolve: ${e.getMessage}"

    def isDereference(owner: Type, name: String): Boolean = name == references.dereference && isReferenceType(owner)

    // 1. the sections, one per class (5.3, 5.4)
    for rules <- sections do
      val label = rules.toString
      if rules.vocabulary ne dsl then
        problems += s"$label was written with another vocabulary object than the one the policy is built with (F21)"
      else
        rules.root.tpe.classSymbol match
          case None =>
            problems += s"$label: ${rules.root.tpe.show} names no class; a section is written for a class or a trait (5.3)"
          case Some(symbol) =>
            registry.bySymbol(symbol) match
              case None =>
                problems += s"$label: ${rules.root.tpe.show} is not described by Scala EE Reflection; a class named by a section must be (5.4)"
              case Some(descriptor) =>
                bySymbol.get(symbol.value) match
                  case Some(other) =>
                    problems += s"$label: ${descriptor.name} has a section already, ${other.label}; a type has one section (5.3)"
                  case None =>
                    val section = Section(label, descriptor)
                    bySymbol(symbol.value) = section
                    check(rules, section)
                    accepted += ((rules, section))

    // 2. one owner path along the linearisation (F11)
    val sectionList = bySymbol.values.toVector
    for s <- sectionList if s.owner != null; t <- sectionList if (t ne s) && t.owner != null do
      if s.descriptor.isSubclassOf(t.descriptor) then
        problems += s"${s.label}: ownedBy(${s.owner.nn.text}): ${s.name} is a ${t.name}, which has ownedBy(${t.owner.nn.text}) " +
          "already; an object has one owner path (5.7, F11)"

    // 3. the classes with tables: every section's class and its described subtypes (5.7, A-PP6)
    val classes = mutable.LinkedHashMap.empty[String, ClassDescriptor[?]]
    for s <- sectionList do
      classes.getOrElseUpdate(s.descriptor.id.value, s.descriptor)
      registry.subtypesOf(using new TypeToken[Any](Type.Class(s.descriptor.id))).foreach(d => classes.getOrElseUpdate(d.id.value, d))

    def linear(d: ClassDescriptor[?]): Vector[Section] =
      d.baseTypes.iterator.flatMap(_.classSymbol).flatMap(s => bySymbol.get(s.value)).toVector
    val linearOf   = classes.view.mapValues(linear).toMap
    def ownerOf(d: ClassDescriptor[?]): Option[Section] = linearOf(d.id.value).find(_.owner != null)

    // 4. settings and facts: one setting per name, one fact per name (5.7, 8.1, R-PP11); a slot per fact (7.1)
    val factSlots    = mutable.LinkedHashMap.empty[Fact[?, ?], Int]
    val sharingFacts = mutable.HashSet.empty[Fact[?, ?]]
    val settings     = mutable.LinkedHashMap.empty[String, mutable.LinkedHashMap[Managed, mutable.LinkedHashSet[String]]]
    val factNames    = mutable.LinkedHashMap.empty[String, mutable.LinkedHashMap[Fact[?, ?], mutable.LinkedHashSet[String]]]
    for (rules, section) <- accepted do
      val ruleValues = rules.grants.map(_.rule) ++ rules.defaults.flatMap(d => d.read.toList ++ d.write.toList)
      ruleValues.flatMap(Rule.leaves).foreach {
        case m: Rule.OnSetting if m.fact ne dsl.sharing =>
          problems += s"${section.label}: ${m.name} is a rule of another vocabulary object, whose fact sharing the session of this " +
            "policy never loads; name the setting with the managed of the vocabulary object the policy is built with (8.1, F21)"
          factSlots.getOrElseUpdate(m.fact, factSlots.size) // compiled all the same, so that every problem is reported
        case m: Rule.OnSetting =>
          settings.getOrElseUpdate(m.setting.name, mutable.LinkedHashMap.empty).getOrElseUpdate(m.setting, mutable.LinkedHashSet.empty) += section.label
          factNames.getOrElseUpdate(m.fact.name, mutable.LinkedHashMap.empty).getOrElseUpdate(m.fact, mutable.LinkedHashSet.empty) += section.label
          factSlots.getOrElseUpdate(m.fact, factSlots.size)
          sharingFacts += m.fact
        case a: Rule.Asks[?] =>
          factNames.getOrElseUpdate(a.fact.name, mutable.LinkedHashMap.empty).getOrElseUpdate(a.fact, mutable.LinkedHashSet.empty) += section.label
          factSlots.getOrElseUpdate(a.fact, factSlots.size)
        case _ =>
      }
    for (name, declared) <- settings if declared.size > 1 do
      problems += s"${declared.size} settings are named $name (" +
        declared.map((m, in) => s"$m in ${in.mkString(" and ")}").mkString(", ") +
        "); a setting is declared once, as a value, and named in the grants that use it, since its name is stored data (8.1, R-PP11)"
    for (name, declared) <- factNames if declared.size > 1 do
      problems += s"${declared.size} facts are named $name (" +
        declared.map((_, in) => in.mkString(" and ")).mkString("; ") +
        "); a fact is declared once, and its name identifies it in messages (7.1)"

    // 5. compiled rules, one per rule value; one slot per caller rule
    val compiledRules = mutable.HashMap.empty[Rule[?], CompiledRule]
    val slots         = mutable.HashMap.empty[Rule.Caller[?], Int]
    def compile(rule: Rule[?]): CompiledRule =
      val known = compiledRules.get(rule)
      if known.isDefined then known.get
      else
        val made = rule match
          case c: Rule.Caller[?]  => CompiledRule.CallerLeaf(slots.getOrElseUpdate(c, slots.size), c.test.asInstanceOf[Any => Boolean], c.label)
          case t: Rule.Test[?, ?] => CompiledRule.TestLeaf(t.test.asInstanceOf[(Any, Any) => Boolean], t.label)
          case m: Rule.OnSetting  => CompiledRule.SettingLeaf(factSlots(m.fact), m.setting, m.name)
          case a: Rule.Asks[?]    => CompiledRule.AsksLeaf(factSlots(a.fact), a.question.asInstanceOf[Any => Option[Any]],
                                       a.decide.asInstanceOf[(Any, Option[Any]) => Boolean], a.name)
          case a: Rule.And[?]     => CompiledRule.And(compile(a.left), compile(a.right), a.name)
          case o: Rule.Or[?]      => CompiledRule.Or(compile(o.left), compile(o.right), o.name)
          case n: Rule.Not[?]     => CompiledRule.Not(compile(n.rule), n.name)
          case r if r eq Rule.Everyone => CompiledRule.Const(Answer.Yes, "everyone")
          case r if r eq Rule.Nobody   => CompiledRule.Const(Answer.No, "nobody")
          case r if r eq Rule.Owner    => CompiledRule.OwnerLeaf
          case _                       => CompiledRule.NewLeaf
        compiledRules(rule) = made
        made
    val hidden = CompiledRule.Const(Answer.No, "hidden")

    // the first setting a read rule names: a description offers it to the owner (8.4, 10)
    def settingOf(rule: Rule[?]): Managed | Null =
      Rule.leaves(rule).collectFirst { case m: Rule.OnSetting => m.setting }.orNull

    // 6. a table per class (5.4), and the completeness check (5.7)
    val undecided = mutable.ArrayBuffer.empty[String]
    val holdsCache = mutable.HashMap.empty[String, Boolean]

    /** Whether a property of this type may hold an object whose class inherits its owner (F14): conservative where the
      * type names no class.
      */
    def mayHoldInheriting(t: Type): Boolean =
      t.classSymbol match
        case None => true
        case Some(symbol) =>
          holdsCache.getOrElseUpdate(symbol.value, {
            val candidates = registry.bySymbol(symbol).toSeq ++ registry.subtypesOf(using new TypeToken[Any](Type.Class(symbol)))
            candidates.exists(c => references.isReference(c) || (classes.contains(c.id.value) && ownerOf(c).isEmpty))
          }) || t.typeArguments.exists(mayHoldInheriting)

    val tables = classes.values.toVector.zipWithIndex.map { (d, index) =>
      val model       = resolver.resolve(d).asInstanceOf[PropertyModel[?]]
      val sectionsOf  = linearOf(d.id.value)
      val own         = bySymbol.get(d.id.value)
      val entries     = new java.util.HashMap[AnyRef, Entry]()
      val byName      = new java.util.HashMap[String, Entry]()
      var decidedCount = 0
      val pending     = mutable.ArrayBuffer.empty[LogicalProperty[?]]

      def granted(slots: Section => mutable.HashMap[String, (Rule[?], String)], p: LogicalProperty[?]): Option[Decided] =
        sectionsOf.iterator.flatMap(s => slots(s).get(p.name).map(g => (s, g))).nextOption().map { case (s, (rule, shown)) =>
          val source = if s.descriptor.id == d.id then "" else s.name
          if shown.startsWith("hidden(") then Decided(hidden, "hidden", source) else Decided(compile(rule), rule.name, source, settingOf(rule))
        }

      model.properties.foreach { p =>
        val read     = granted(_.reads, p)
        val write    = granted(_.writes, p)
        val declarer = bySymbol.get(p.member.declaringClass.id.value)
        val default  = declarer.flatMap(s => Option(s.default))
        val source   = declarer.fold("")(s => if s.descriptor.id == d.id then "default" else s"default of ${s.name}")
        val readOut  = read.orElse(default.flatMap(_.read).map(r => Decided(compile(r), r.name, source, settingOf(r)))).getOrElse(Decided.refused)
        val writeOut = write.orElse(default.flatMap(_.write).filter(_ => p.isWritable).map(r => Decided(compile(r), r.name, source)))
          .getOrElse(Decided.refused)
        val decided = read.isDefined || write.isDefined || default.exists(g => g.read.isDefined && g.write.isDefined)
        if decided then decidedCount += 1 else pending += p
        val entry = Entry(p, readOut, writeOut)
        entries.put(p.member, entry)
        byName.put(p.name, entry)
      }
      pending.foreach { p =>
        val declaring = p.member.declaringClass
        val where     = s"${d.name}.${p.name} (declared in ${declaring.name})"
        undecided += (bySymbol.get(declaring.id.value) match
          case Some(s) => s"$where: add readable, writable or hidden to ${s.label}, or a default"
          case None =>
            own match
              // a default of rules[d] covers only d's own members (5.4), so it is no remedy here
              case Some(s) => s"$where: add readable, writable or hidden to ${s.label}"
              case None if declaring.id == d.id =>
                val from = sectionsOf.headOption.fold("")(_.name)
                s"$where: ${d.name} has no rules; it inherits those of $from for $decidedCount ${if decidedCount == 1 then "property" else "properties"}"
              case None =>
                val from = sectionsOf.headOption.fold("")(_.name)
                s"$where: neither ${d.name} nor ${declaring.name} has rules; ${d.name} inherits those of $from for $decidedCount " +
                  (if decidedCount == 1 then "property" else "properties")
        )
      }

      val ownerSection = ownerOf(d)
      def reads(r: CompiledRule): Boolean = r.readsOwner || r.readsObject || r.readsFact
      val readsOwnerOrObject = model.properties.exists { p =>
        val e = entries.get(p.member)
        reads(e.read.rule) || reads(e.write.rule)
      }
      val holdsInheriting = model.properties.exists {
        case s: LogicalProperty.Scalar[?] => mayHoldInheriting(s.valueType)
        case p: LogicalProperty.Plain[?]  => mayHoldInheriting(p.valueType)
        case l: LogicalProperty.ListOf[?] => mayHoldInheriting(l.elementType)
        case s: LogicalProperty.SetOf[?]  => mayHoldInheriting(s.elementType)
        case m: LogicalProperty.MapOf[?]  => mayHoldInheriting(m.keyType) || mayHoldInheriting(m.valueType)
      }
      ClassTable(d, model, index, entries, byName, ownerSection.fold[OwnerPath | Null](null)(_.owner), ownerSection.fold("")(_.name),
        shareable = !readsOwnerOrObject && !holdsInheriting)
    }

    if problems.nonEmpty || undecided.nonEmpty then
      val n = undecided.size
      val notDecided = s"$n ${if n == 1 then "property is" else "properties are"} not decided"
      val message =
        if problems.isEmpty then s"[scala-ee-property-policy] $notDecided:\n" + undecided.map("  " + _).mkString("\n")
        else
          val head = s"[scala-ee-property-policy] the policy cannot be built: ${problems.size} " +
            s"${if problems.size == 1 then "problem" else "problems"}${if n > 0 then s", and $notDecided" else ""}:"
          (head +: (problems.map("  " + _) ++ (if n > 0 then (s"  $notDecided:" +: undecided.map("    " + _)) else Nil))).mkString("\n")
      throw PolicyException((problems ++ undecided).toVector, message)

    val byClass = new java.util.HashMap[String, ClassTable]()
    tables.foreach(t => byClass.put(t.descriptor.id.value, t))

    // 7. what a condition cannot tell apart on rows of a type (9.1, the first limit): a rule or an owner path that
    // differs in a described subtype. Rules are compared as compiled, one per rule value, so an inherited grant is the
    // same rule.
    tables.foreach { t =>
      val below = registry.subtypesOf(using new TypeToken[Any](Type.Class(t.descriptor.id))).flatMap(s => Option(byClass.get(s.id.value)))
      if below.nonEmpty then
        t.ownerVaries = below.exists(u => u.ownerPath ne t.ownerPath)
        t.model.properties.foreach { p =>
          val e = t.byName.get(p.name)
          below.foreach { u =>
            val f = u.byName.get(p.name)
            if f == null || !(f.read.rule eq e.read.rule) then t.readVaries += p.name
            if f == null || !(f.write.rule eq e.write.rule) then t.writeVaries += p.name
          }
        }
    }
    val referenceClasses = new java.util.HashSet[Class[?]]()
    if references ne ReferenceSupport.none then
      registry.classes.foreach(c => if references.isReference(c) then referenceClasses.add(c.runtimeClass))
    val facts = factSlots.keys.toArray
    Compiled(resolver, references, tables.toArray, byClass, slots.size, referenceClasses, facts, facts.map(sharingFacts.contains))

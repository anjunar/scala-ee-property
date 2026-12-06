package com.anjunar.scalaee.property.policy

import com.anjunar.scalaee.property.path.{PathStep, PropertyPath}

/** The bounds of a `prepare` (docs/policy/ARCHITECTURE.md 7.2): paths from the type of the walk's roots, with the
  * meaning a view of the mapper has (JM 7.2). A path selects every property on its way, and a path that ends at a
  * property selects everything below it. `each` and `eachValue` walk into the elements and values of the property
  * before them; a map's keys are not walked. The step through a declared reference wrapper is a step like any other
  * (`_.author.get.title`); a path that ends at the reference selects its target and everything below it (5.8).
  *
  * The mapper's bridge computes the bounds of a call from its bindings: the view, its narrowings and every property
  * marked `@JsonAlways` (11.2, F3). The paths are compiled into a tree once, when the bounds are made, and walked beside
  * the data (Prop. 23.8).
  */
final class Bounds private (val paths: Vector[PropertyPath[?, ?]], everything: Boolean):
  private[policy] val tree: Bounds.Node =
    if everything then Bounds.Node.All
    else
      val root = new Bounds.Node
      paths.foreach { path =>
        var node = root
        var done = false
        val steps = path.steps.iterator
        while !done && steps.hasNext do
          steps.next() match
            case PathStep.Member(name) =>
              var child = node.children.get(name)
              if child == null then
                child = new Bounds.Node
                node.children.put(name, child)
              node = child
            case PathStep.Element | PathStep.Value => // the elements and values of the property before
            case PathStep.Key                      => done = true // keys are not walked
        if !done then node.all = true
      }
      root

  override def toString: String =
    if tree eq Bounds.Node.All then "Bounds.everything" else paths.map(_.render).mkString("Bounds(", ", ", ")")

object Bounds:
  /** No bounds: the walk goes wherever the policy lets it (7.2). */
  val everything: Bounds = new Bounds(Vector.empty, true)

  /** The bounds these paths select. Without paths nothing is selected. */
  def apply(paths: PropertyPath[?, ?]*): Bounds = new Bounds(paths.toVector, false)

  /** A node of the compiled tree: its children by member name; `all` where a path ends. */
  private[policy] final class Node:
    var all: Boolean = false
    val children     = new java.util.HashMap[String, Node]()

    /** The node of the property `name`, `All` for everything below, `null` where it is not selected. */
    def select(name: String): Node | Null =
      if all then Node.All
      else
        val c = children.get(name)
        if c == null then null else if c.all then Node.All else c

  private[policy] object Node:
    /** Everything below. */
    val All: Node =
      val n = new Node
      n.all = true
      n

package com.anjunar.scalaee.property.policy.internal

import com.anjunar.scalaee.property.policy.SharingKey

/** The answers of one fact in one session (docs/policy/ARCHITECTURE.md 7.1, 15.1): by question, an answer, or `NoData`
  * for a question that was asked and has no entry in the loader's answer. A question without an entry here is not
  * loaded. Confined to its session; grows with the questions of one request and goes with it.
  */
private[policy] class FactTable:
  private val answers = new java.util.HashMap[Any, AnyRef]()

  /** The answer, `NoData`, or `null` where the question is not loaded. */
  def get(question: Any): AnyRef | Null = answers.get(question)

  def put(question: Any, answer: AnyRef): Unit = answers.put(question, answer)

  final def isLoaded(question: Any): Boolean = get(question) != null

private[policy] object FactTable:
  /** Asked, and no data (7.1): a rule receives `None`. */
  object NoData:
    override def toString: String = "no data"

/** The answers of the fact `sharing` (8.1), by owner and then by setting name, so that a decision finds a sharing
  * without making a key (A-PP4, B-PP1).
  */
private[policy] final class SharingTable extends FactTable:
  private val byOwner = new java.util.HashMap[Any, java.util.HashMap[String, AnyRef]]()

  /** The sharing of `owner` for the setting `setting`, `NoData`, or `null` where it is not loaded. */
  def sharing(owner: Any, setting: String): AnyRef | Null =
    val settings = byOwner.get(owner)
    if settings == null then null else settings.get(setting)

  override def get(question: Any): AnyRef | Null = question match
    case k: SharingKey[?] => sharing(k.owner, k.setting)
    case _                => null

  override def put(question: Any, answer: AnyRef): Unit = question match
    case k: SharingKey[?] =>
      var settings = byOwner.get(k.owner)
      if settings == null then
        settings = new java.util.HashMap[String, AnyRef]()
        byOwner.put(k.owner, settings)
      settings.put(k.setting, answer)
    case _ =>

package com.anjunar.scalaee.property

// Stand-ins with the names and type parameters of the proposed public types (architecture document, section 4).
// Only what the probe needs to construct and read values; no observability.

trait ReadOnlyProperty[+T]:
  def get: T

final class Property[T](private var value: T) extends ReadOnlyProperty[T]:
  def get: T                 = value
  def set(newValue: T): Unit = value = newValue

trait ReadOnlyListProperty[+T]:
  def size: Int
final class ListProperty[T] extends ReadOnlyListProperty[T]:
  private val elements = scala.collection.mutable.ArrayBuffer.empty[T]
  def size: Int        = elements.size
  def add(t: T): Unit  = elements += t

trait ReadOnlySetProperty[+T]
final class SetProperty[T] extends ReadOnlySetProperty[T]

trait ReadOnlyMapProperty[K, +V]
final class MapProperty[K, V] extends ReadOnlyMapProperty[K, V]

def computed[T](body: => T): ReadOnlyProperty[T] = new ReadOnlyProperty[T]:
  def get: T = body

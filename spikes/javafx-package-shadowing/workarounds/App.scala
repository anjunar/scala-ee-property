package app

import lib.property.javafx.*
import javafx.beans.property.SimpleStringProperty

object BridgeOnly:
  def text: String = SimpleStringProperty("the bridge's own wildcard import shadows nothing: " + Bridge.hello).get

object App:
  def main(args: Array[String]): Unit =
    println(First.text)
    println(Root.text)
    println(BridgeOnly.text)

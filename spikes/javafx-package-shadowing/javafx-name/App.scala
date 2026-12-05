package app

import lib.property.*
import javafx.beans.property.SimpleStringProperty

object App:
  def main(args: Array[String]): Unit = println(SimpleStringProperty("javafx resolved").get)

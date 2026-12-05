package app

import lib.property.*
import _root_.javafx.beans.property.SimpleStringProperty

object Root:
  def text: String = SimpleStringProperty("_root_.javafx after the wildcard import").get

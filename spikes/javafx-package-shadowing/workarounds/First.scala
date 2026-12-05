package app

// The JavaFX imports first: an import is resolved against the imports before it.
import javafx.beans.property.SimpleStringProperty
import lib.property.*

object First:
  def text: String = SimpleStringProperty("imports of javafx before the wildcard import").get

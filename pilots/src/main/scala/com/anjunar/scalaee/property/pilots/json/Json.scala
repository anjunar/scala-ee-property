package com.anjunar.scalaee.property.pilots.json

/** A minimal JSON tree for the JSON pilot (phase 4 (a)): the mapper's own concern (13.1), not the core's. Numbers keep
  * their literal text, so that the mapper decodes them by the logical type (an `Int`, a `Long`) without a `Double` in
  * between; objects keep the order of their keys.
  */
enum Json:
  case Null
  case Bool(value: Boolean)
  case Num(text: String)
  case Str(value: String)
  case Arr(elements: Vector[Json])
  case Obj(fields: Vector[(String, Json)])

  def kind: String = this match
    case Null    => "null"
    case Bool(_) => "a boolean"
    case Num(_)  => "a number"
    case Str(_)  => "a string"
    case Arr(_)  => "an array"
    case Obj(_)  => "an object"

  def render: String =
    val b = new StringBuilder
    Json.write(this, b)
    b.toString

object Json:
  def obj(fields: (String, Json)*): Obj = Obj(fields.toVector)

  extension (o: Obj) def get(key: String): Option[Json] = o.fields.collectFirst { case (k, v) if k == key => v }

  private def write(j: Json, b: StringBuilder): Unit = j match
    case Null       => b ++= "null"
    case Bool(v)    => b ++= v.toString
    case Num(t)     => b ++= t
    case Str(s)     => quote(s, b)
    case Arr(es)    =>
      b += '['
      var first = true
      for e <- es do
        if !first then b += ','
        first = false
        write(e, b)
      b += ']'
    case Obj(fs)    =>
      b += '{'
      var first = true
      for (k, v) <- fs do
        if !first then b += ','
        first = false
        quote(k, b)
        b += ':'
        write(v, b)
      b += '}'

  private def quote(s: String, b: StringBuilder): Unit =
    b += '"'
    for c <- s do
      c match
        case '"'          => b ++= "\\\""
        case '\\'         => b ++= "\\\\"
        case '\n'         => b ++= "\\n"
        case c if c < ' ' =>
          b ++= (if c < 16 then "\\u000" else "\\u00")
          b ++= Integer.toHexString(c.toInt)
        case c            => b += c
    b += '"'

  /** Parses `text`; `IllegalArgumentException` with the offset for malformed input. */
  def parse(text: String): Json =
    val p = new Parser(text)
    val v = p.value()
    p.end()
    v

  private final class Parser(s: String):
    private var i = 0

    private def fail(what: String): Nothing = throw new IllegalArgumentException(s"malformed JSON at $i: $what")
    private def ws(): Unit = while i < s.length && s(i).isWhitespace do i += 1
    private def peek: Char = { ws(); if i < s.length then s(i) else fail("unexpected end") }
    private def take(c: Char): Unit = if peek == c then i += 1 else fail(s"expected '$c'")
    private def word(w: String, v: Json): Json =
      if s.startsWith(w, i) then { i += w.length; v } else fail(s"expected $w")

    def end(): Unit = { ws(); if i != s.length then fail("trailing text") }

    def value(): Json = peek match
      case '{' =>
        i += 1
        val fs = Vector.newBuilder[(String, Json)]
        if peek == '}' then i += 1
        else
          var more = true
          while more do
            val k = string()
            take(':')
            fs += k -> value()
            if peek == ',' then i += 1 else { take('}'); more = false }
        Obj(fs.result())
      case '[' =>
        i += 1
        val es = Vector.newBuilder[Json]
        if peek == ']' then i += 1
        else
          var more = true
          while more do
            es += value()
            if peek == ',' then i += 1 else { take(']'); more = false }
        Arr(es.result())
      case '"' => Str(string())
      case 't' => word("true", Bool(true))
      case 'f' => word("false", Bool(false))
      case 'n' => word("null", Null)
      case c if c == '-' || c.isDigit =>
        val start = i
        i += 1
        while i < s.length && (s(i).isDigit || ".eE+-".contains(s(i))) do i += 1
        Num(s.substring(start, i))
      case c => fail(s"unexpected '$c'")

    private def string(): String =
      take('"')
      val b = new StringBuilder
      while i < s.length && s(i) != '"' do
        if s(i) == '\\' then
          i += 1
          if i >= s.length then fail("unexpected end")
          s(i) match
            case 'n' => b += '\n'
            case 't' => b += '\t'
            case 'u' =>
              if i + 4 >= s.length then fail("short \\u escape")
              b += Integer.parseInt(s.substring(i + 1, i + 5), 16).toChar
              i += 4
            case c   => b += c
        else b += s(i)
        i += 1
      if i >= s.length then fail("unterminated string")
      i += 1
      b.toString

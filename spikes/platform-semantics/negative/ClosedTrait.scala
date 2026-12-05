//> using scala 3.9.0

// Evidence E-P2, negative case: a public trait with a package-private abstract member cannot be implemented outside
// its package, which keeps the read-only property types closed without `sealed` (ADR-P02).
// Expected: compilation fails for user.Mine.
//
//   scala-cli compile spikes/platform-semantics/negative/ClosedTrait.scala

package lib:
  trait ReadOnly[+T]:
    def get: T
    private[lib] def node: AnyRef

  final class Impl[T](value: T) extends ReadOnly[T]:
    def get: T                    = value
    private[lib] def node: AnyRef = this

package user:
  final class Mine extends lib.ReadOnly[Int]:
    def get: Int = 1

// Compares JMH JSON results of A (before XR-O2, 7d8d35d) and B (v1.0.0) round by round: the median of each benchmark's measurement
// iterations, the ratio B/A per round, and the allocation per operation.
// Usage: node ab-compare.mjs <dir> <round>...
import { readFileSync, existsSync } from "node:fs";

const [dir, ...rounds] = process.argv.slice(2);
const load = (file) => {
  if (!existsSync(file)) return new Map();
  const text = readFileSync(file, "utf8").trim();
  if (!text) return new Map();
  const m = new Map();
  for (const r of JSON.parse(text)) {
    const name = r.benchmark.replace("com.anjunar.scalaee.property.bench.", "");
    const params = r.params ? Object.entries(r.params).map(([k, v]) => `${k}=${v}`).join(",") : "";
    const key = params ? `${name} (${params})` : name;
    const raw = r.primaryMetric.rawData.flat().slice().sort((a, b) => a - b);
    const median = raw.length % 2 ? raw[(raw.length - 1) / 2] : (raw[raw.length / 2 - 1] + raw[raw.length / 2]) / 2;
    const alloc = r.secondaryMetrics?.["gc.alloc.rate.norm"]?.score;
    m.set(key, { median, unit: r.primaryMetric.scoreUnit, alloc });
  }
  return m;
};
const f = (x, d = 2) => (x === undefined || x === null || Number.isNaN(x) ? "n/a" : x.toFixed(d));
const data = rounds.map((r) => ({ r, A: load(`${dir}/A-${r}.json`), B: load(`${dir}/B-${r}.json`) }));
const keys = [...new Set(data.flatMap((d) => [...d.A.keys(), ...d.B.keys()]))].sort();
const head = ["Benchmark", ...data.flatMap((d) => [`A${d.r}`, `B${d.r}`, `B/A ${d.r}`]), "alloc A (B/op)", "alloc B (B/op)"];
console.log(`| ${head.join(" | ")} |`);
console.log(`|${head.map((_, i) => (i === 0 ? "---" : "---:")).join("|")}|`);
for (const k of keys) {
  const cells = [k];
  let allocA, allocB;
  for (const d of data) {
    const a = d.A.get(k), b = d.B.get(k);
    cells.push(a ? f(a.median) : "", b ? f(b.median) : "", a && b ? f(b.median / a.median, 3) : "");
    allocA ??= a?.alloc;
    allocB ??= b?.alloc;
  }
  cells.push(f(allocA, 1), f(allocB, 1));
  console.log(`| ${cells.join(" | ")} |`);
}

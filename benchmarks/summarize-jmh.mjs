// Summarises a JMH JSON result file (-rf json) as a Markdown table: the median of the measurement iterations (17.3:
// "times are medians"), the mean with its error, and the allocation per operation from -prof gc.
// Usage: node benchmarks/summarize-jmh.mjs <result.json> [title]
import { readFileSync } from "node:fs";

const [file, title] = process.argv.slice(2);
if (!file) {
  console.error("usage: node benchmarks/summarize-jmh.mjs <result.json> [title]");
  process.exit(2);
}
const results = JSON.parse(readFileSync(file, "utf8"));
const fmt = (x, digits = 2) => (x === undefined || x === null || Number.isNaN(x) ? "n/a" : x.toFixed(digits));

const first = results[0];
console.log(`# ${title ?? "JMH results"}`);
console.log("");
console.log(`JMH ${first.jmhVersion}; JVM ${first.vmName} ${first.vmVersion}; ${first.jvmArgs.join(" ") || "no extra JVM arguments"}`);
console.log(`Mode ${first.mode}; ${first.forks} forks x ${first.measurementIterations} iterations of ${first.measurementTime}, warm-up ${first.warmupIterations} x ${first.warmupTime}`);
console.log("");
console.log("| Benchmark | Params | Median | Mean ± error | Unit | Allocated per op |");
console.log("|---|---|---:|---:|---|---:|");
for (const r of results) {
  const name = r.benchmark.replace("com.anjunar.scalaee.property.bench.", "");
  const params = r.params ? Object.entries(r.params).map(([k, v]) => `${k}=${v}`).join(", ") : "";
  const m = r.primaryMetric;
  const median = m.scorePercentiles?.["50.0"];
  const alloc = r.secondaryMetrics?.["gc.alloc.rate.norm"];
  const allocText = alloc ? `${fmt(alloc.score, 3)} ${alloc.scoreUnit}` : "n/a";
  console.log(`| ${name} | ${params} | ${fmt(median)} | ${fmt(m.score)} ± ${fmt(m.scoreError)} | ${m.scoreUnit} | ${allocText} |`);
}

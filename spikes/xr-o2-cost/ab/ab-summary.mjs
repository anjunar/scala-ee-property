import { readFileSync } from "node:fs";
const [dir, ...rounds] = process.argv.slice(2);
const load = (f) => new Map(JSON.parse(readFileSync(f, "utf8")).map(r => {
  const name = r.benchmark.replace("com.anjunar.scalaee.property.bench.", "");
  const p = r.params ? Object.entries(r.params).map(([k, v]) => `${k}=${v}`).join(",") : "";
  const raw = r.primaryMetric.rawData.flat().sort((a, b) => a - b);
  const med = raw.length % 2 ? raw[(raw.length - 1) / 2] : (raw[raw.length / 2 - 1] + raw[raw.length / 2]) / 2;
  return [`${name} (${p})`, { med, alloc: r.secondaryMetrics?.["gc.alloc.rate.norm"]?.score }];
}));
const d = rounds.map(r => ({ r, A: load(`${dir}/A-${r}.json`), B: load(`${dir}/B-${r}.json`) }));
const keys = [...d[0].A.keys()].sort();
let logs = {}; let allocDiff = [];
for (const k of keys) {
  const ratios = d.map(x => x.B.get(k).med / x.A.get(k).med);
  const group = k.startsWith("baseline") || k.includes(".baseline") ? "baseline" : k.split(".")[1].slice(0, 4);
  (logs[group] ??= []).push(...ratios.map(Math.log));
  const al = d.map(x => [x.A.get(k).alloc, x.B.get(k).alloc]);
  const maxRel = Math.max(...al.flat().map(v => Math.abs(v - al[0][0]) / Math.max(1, al[0][0])));
  if (maxRel > 0.001) allocDiff.push(`${k}: ${al.map(([a, b]) => `${a.toFixed(1)}/${b.toFixed(1)}`).join(" ")}`);
  console.log(`${k}\t${ratios.map(x => x.toFixed(3)).join("\t")}\tmean ${(ratios.reduce((a, b) => a + b) / ratios.length).toFixed(3)}`);
}
for (const [g, l] of Object.entries(logs)) console.log(`geomean ${g}: ${Math.exp(l.reduce((a, b) => a + b) / l.length).toFixed(3)} over ${l.length} ratios`);
const all = Object.entries(logs).filter(([g]) => g !== "baseline").flatMap(([, l]) => l);
console.log(`geomean of all budget benchmarks: ${Math.exp(all.reduce((a, b) => a + b) / all.length).toFixed(3)} over ${all.length}; min ${Math.exp(Math.min(...all)).toFixed(3)} max ${Math.exp(Math.max(...all)).toFixed(3)}`);
console.log("allocation differences (A/B per round):"); allocDiff.forEach(x => console.log("  " + x));

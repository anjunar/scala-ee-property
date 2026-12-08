# XR-O5: the containment hook, modelled (E-P80)

The model of architecture 7.10 before it was built: `prototype.patch` adds the hook to a copy of the core of v1.0.0
(named `contain` there, `containment` in the built API), and `Model.scala` runs 17 scenarios against it, each with
checks. `internal.XrO5.reportFirst` exists in the prototype only, for scenario 15.

```bash
mkdir -p <dir> && git archive v1.0.0 core/src/main/scala | tar -x -C <dir>
cd <dir> && git apply --ignore-whitespace <repo>/spikes/xr-o5-containment/prototype.patch
```

Then, from PowerShell (scala-cli is on its path only):

```powershell
scala-cli run <repo>/spikes/xr-o5-containment/Model.scala core/src/main/scala --server=false
scala-cli run <repo>/spikes/xr-o5-containment/Model.scala core/src/main/scala --server=false --js
```

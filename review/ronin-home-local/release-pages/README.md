# What the public pages say once a version is signed

`build.sh release` puts these texts into the parts of [README.md](../../../README.md) and [downloads/README.md](../../../downloads/README.md) that stand between `<!-- page … -->` and `<!-- end -->`. Until then the pages describe the version people can download now.

One folder per version, one file per part. `@version@` and `@checks@` are filled in while signing. Without the folder for its version, nothing is signed: the pages would go on describing the version before.

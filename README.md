# Overview

<div style="text-align: center">

[![Java CI with Gradle](https://github.com/astrapi69/gen-tree/actions/workflows/gradle.yml/badge.svg)](https://github.com/astrapi69/gen-tree/actions/workflows/gradle.yml)
[![Coverage Status](https://codecov.io/gh/astrapi69/gen-tree/branch/develop/graph/badge.svg)](https://codecov.io/gh/astrapi69/gen-tree)
[![Mutation Coverage](https://img.shields.io/badge/mutation%20coverage-97%25-brightgreen)](docs/MUTATION_TESTING.md)
[![Open Issues](https://img.shields.io/github/issues/astrapi69/gen-tree.svg?style=flat)](https://github.com/astrapi69/gen-tree/issues)
[![Maven Central](https://img.shields.io/maven-central/v/io.github.astrapi69/gen-tree.svg)](https://central.sonatype.com/artifact/io.github.astrapi69/gen-tree)
[![Javadocs](http://www.javadoc.io/badge/io.github.astrapi69/gen-tree.svg)](http://www.javadoc.io/doc/io.github.astrapi69/gen-tree)
[![MIT license](http://img.shields.io/badge/license-MIT-brightgreen.svg?style=flat)](http://opensource.org/licenses/MIT)
[![Donate](https://img.shields.io/badge/donate-❤-ff2244.svg)](https://www.paypal.com/cgi-bin/webscr?cmd=_s-xclick&hosted_button_id=GVBTWLRAZ7HB8)
[![Hits Of Code](https://hitsofcode.com/github/astrapi69/gen-tree?branch=develop)](https://hitsofcode.com/github/astrapi69/gen-tree/view?branch=develop)

</div>

The gen-tree repository holds a generic model for simple and binary tree objects. It is the reference Java
implementation of [`ITree<V, T>`](https://github.com/astrapi69/tree-api): mutable, parent-pointer nodes with
navigation, search, mutation and traversal built in. A TypeScript redesign of the same model — immutable nodes,
copy-on-write mutation, generator-based traversal — lives in [`tree-kit`](https://github.com/astrapi69/tree-kit).

## Node types

| Type | Shape | Use it when |
|---|---|---|
| `BaseTreeNode<V, K>` | value `V`, id `K`, parent pointer, children collection | the default choice — id-addressable nodes with the full `ITree` contract |
| `TreeNode<V>` | value `V`, parent pointer, children collection, no separate id | the value itself is identity enough |
| `SimpleTreeNode<V, K>` | leftmost-child / right-sibling links instead of a children collection | many siblings, memory matters more than `O(1)` child access |
| `TreeIdNode<T, K>` | `id`, `parentId`, `childrenIds` — ids only, no object references | persistence: the only one of these that is cycle-free and directly serialisable |

All but `TreeIdNode` implement [`IBaseTreeNode<V, K, T>`](src/main/java/io/github/astrapi69/gen/tree/api/IBaseTreeNode.java) /
[`ITreeNode<V, T>`](src/main/java/io/github/astrapi69/gen/tree/api/ITreeNode.java), which extend
[`ITree<V, T>`](https://github.com/astrapi69/tree-api) and add the visitor `accept()` plus id-aware `findById()`.

## Quick start

```java
BaseTreeNode<String, Long> root = BaseTreeNode.<String, Long> builder().id(1L).value("root").build();
BaseTreeNode<String, Long> child = BaseTreeNode.<String, Long> builder().id(2L).value("child").build();
root.addChild(child);

root.isRoot();      // true
child.getLevel();   // 1
child.getParent();  // root
root.getAllSiblings(); // siblings in the parent's children collection
```

## Traversal

`accept(Visitor<T>)` is **post-order** by default — every child is visited before its parent:

```java
root.accept(node -> System.out.println(node.getValue())); // child, then root
```

For pre-order (parent before its children), go through the static handler directly with `visitBefore = true`:

```java
BaseTreeNodeVisitorHandlerExtensions.accept(root, node -> System.out.println(node.getValue()), true);
```

`traverse()` and `toList()` collect the same post-order walk into a `Collection<T>` / `List<T>`; `findByValue(V)` /
`findAllByValue(V)` search it for a matching value.

## Query and transform utilities

Added alongside the [tree-kit](https://github.com/astrapi69/tree-kit) port — same vocabulary as its `height` /
`lowestCommonAncestor` / `filterTree` / `cloneSubtree` / `reduceTree`, adapted to this library's mutable node model
(`filterTree` mutates the tree in place here; tree-kit's copy-on-write equivalent returns a new one):

```java
root.height();                                      // 0 for a leaf, deepest descent below this node
root.lowestCommonAncestor(otherNode);                // deepest shared ancestor, or null if unrelated
root.filterTree(node -> node.getValue() != null);    // keep matches, promote a dropped node's survivors
root.cloneSubtree(node -> node.toBuilder().build());  // deep, detached copy from a caller-supplied node copier
root.reduceTree(0, (count, node) -> count + 1, TraversalType.PREORDER); // fold, the tree-shaped Stream.reduce
```

`filterTree` is a *reparenting* filter, not a subtree prune: when a node fails the predicate, its surviving
descendants are promoted to the nearest surviving ancestor instead of being dropped with it — the behaviour
`findAllByValue` cannot give you, since that returns a flat list rather than a tree. `cloneSubtree` needs a
node-copier because a generic type parameter cannot be instantiated directly; `node.toBuilder().build()` is safe to
use as one even though Lombok's `toBuilder()` initially carries over the source's children collection by
reference — `cloneSubtree` replaces it with a fresh collection before ever touching it, rather than clearing it in
place, so the source tree is never mutated through that shared reference.

Every method above is also available as a static utility taking the node explicitly, for callers that prefer it:
`ITreeNodeHandlerExtensions.height(node)`, `.lowestCommonAncestor(a, b)`, `.filterTree(node, predicate)`,
`.cloneSubtree(node, copier)`, `.reduceTree(node, seed, accumulator, traversalType)`.

## Flat ⇄ tree conversion

`BaseTreeNodeTransformer` converts a `BaseTreeNode` tree to and from `TreeIdNode` — the id-only shape a database row
or a JSON document can hold without cycles:

```java
Map<Long, TreeIdNode<String, Long>> flat = BaseTreeNodeTransformer.toKeyMap(root);
Map<Long, BaseTreeNode<String, Long>> rebuilt = BaseTreeNodeTransformer.transform(flat);
BaseTreeNode<String, Long> rebuiltRoot = BaseTreeNodeTransformer.getRoot(flat);
```

`transform` fails loudly instead of producing a corrupt tree: a duplicate id, a `parentId` that names no row, an
unknown `childrenIds` reference, or a cycle among the given `TreeIdNode` objects all throw `IllegalStateException`
naming the offending id — the same defects [tree-kit's `buildTreeFromFlat`](https://github.com/astrapi69/tree-kit#strict-by-default-tolerant-on-request)
rejects on the TypeScript side.

## Mutation testing

Every build runs [PIT](https://pitest.org/) with the `STRONGER` mutators over the whole library and fails below a
mutation score of 95 % (`mutationThreshold` in `build.gradle`). It measured 97.2 % (562 of 578 mutants) on 2026-10-17;
[docs/MUTATION_TESTING.md](docs/MUTATION_TESTING.md) has the numbers, how to run it, and the reason each of the 16
surviving mutants survives.

## License

The source code comes under the liberal MIT License, making gen-tree great for all types of
applications.

## Import dependencies to your project

<details>
  <summary>gradle (click to expand)</summary>

## gradle dependency

Replace the variable ${latestVersion} with the current latest
version: [![Maven Central](https://img.shields.io/maven-central/v/io.github.astrapi69/gen-tree.svg)](https://central.sonatype.com/artifact/io.github.astrapi69/gen-tree)

You can first define the version in the ext section and add than the following gradle dependency to
your project `build.gradle` if you want to import the core functionality of gen-tree:

define version in file gradle.properties

```
genTreeVersion=${latestVersion}
```

or in build.gradle ext area

```
    genTreeVersion = "${latestVersion}"
```

then add the dependency to the dependencies area

```
    implementation("io.github.astrapi69:gen-tree:$genTreeVersion")
```

# with new libs.versions.toml file

If you use the new libs.versions.toml file for new automatic catalog versions update

```
[versions]
gen-tree-version= "${latestVersion}"

[libraries]
gen-tree = { module = "io.github.astrapi69:gen-tree", version.ref = "gen-tree-version" }
```

then add the dependency to the dependencies area

```
    implementation libs.gen.tree
```

</details>

<details>
  <summary>Maven (click to expand)</summary>

## Maven dependency

Maven dependency is on the Sonatype Central Portal.
Check out the [Central Portal listing](https://central.sonatype.com/artifact/io.github.astrapi69/gen-tree)
for latest releases.

Add the following maven dependency to your project `pom.xml` if you want to import the core
functionality of gen-tree:

Then you can add the dependency to your dependencies:

    <properties>
        ...

```xml
        <!-- gen-tree version -->
<gen-tree.version>${latestVersion}</gen-tree.version>
```

        ...
    </properties>
        ...
        <dependencies>
        ...

```xml
            <!-- gen-tree DEPENDENCY -->
<dependency>
    <groupId>io.github.astrapi69</groupId>
    <artifactId>gen-tree</artifactId>
    <version>${gen-tree.version}</version>
</dependency>
```

        ...
        </dependencies>

</details>


<details>
  <summary>Snapshots (click to expand)</summary>

## 📸 Snapshots

Snapshots are published to the Sonatype Central Portal's snapshot repository:
[central.sonatype.com/repository/maven-snapshots](https://central.sonatype.com/repository/maven-snapshots/io/github/astrapi69/gen-tree/)

This section describes how to import snapshot versions into your project.
Add the following code snippet to your gradle file in the repositories section:

```
repositories {
   //...
```

```groovy
    maven {
    name "Sonatype Nexus Snapshots"
    url "https://central.sonatype.com/repository/maven-snapshots"
    mavenContent {
        snapshotsOnly()
    }
}
```

```
}
```

</details>

## Semantic Versioning

The versions of gen-tree are maintained with the Semantic Versioning guidelines.

Release version numbers will be incremented in the following format:

`<major>.<minor>.<patch>`

For detailed information on versioning you can visit
the [wiki page](https://github.com/lightblueseas/mvn-parent-projects/wiki/Semantic-Versioning).

## Releasing

What a release consists of, in the order it is run:

1. **One pull request** with the CHANGELOG entry and `projectVersion` without `-SNAPSHOT`, the build green on it and
   `scripts/check-reproducible.sh` reporting the five artifacts identical. The build compares the public API with the
   last release, which `apiBaselineVersion` in `gradle.properties` names.
2. **The release gate** on the head of that pull request: the family's `library-gate.yml` in
   [astrapi69/astrapi69](https://github.com/astrapi69/astrapi69), started by `workflow_dispatch`, once per consumer of
   the family (swing-renderer, swing-tree-component, mystic-crypt-ui), each built and tested against the candidate.
3. **Tag the merge commit** `RELEASE-X.Y` and push the tag. `./gradlew tagRelease` refuses a `-SNAPSHOT` version.
   `publish.yml` uploads to the Central Portal, where the maintainer releases the deployment. A pushed tag is never
   moved or deleted; a failed run is fixed on the branch and run again.
4. **Verify on Central**: the pom, the jar and their `.asc`, and `gpg --verify` reporting the signing subkey.
5. **`main` follows the release**: a fast-forward onto the tag where `main` is an ancestor,
   `git push origin "RELEASE-X.Y^{}:main"`, else a merge of the tag; never a force push.
6. **GitHub release** from the CHANGELOG entry, published after the verification.
7. **Open the next cycle**: `projectVersion` to the next `-SNAPSHOT`, `apiBaselineVersion` to the release, and an
   empty CHANGELOG heading.

## Want to Help and improve it? ###

The source code for gen-tree are on GitHub. Please feel free to fork and send pull requests!

Create your own fork
of [astrapi69/gen-tree/fork](https://github.com/astrapi69/gen-tree/fork)

To share your
changes, [submit a pull request](https://github.com/astrapi69/gen-tree/pull/new/develop).

Don't forget to add new units tests on your changes.

## Contacting the Developers

Do not hesitate to contact the gen-tree developers with your questions, concerns, comments, bug
reports, or feature requests.

- Feature requests, questions and bug reports can be reported at
  the [issues page](https://github.com/astrapi69/gen-tree/issues).

## Note

No animals were harmed in the making of this library.

## Support this project

If gen-tree is useful to you, a star on [GitHub](https://github.com/astrapi69/gen-tree) helps others find it.
Sharing it or reporting a bug helps just as much.

If you would like to contribute financially, the channels are on the repository's Sponsor button, which
reads [.github/FUNDING.yml](.github/FUNDING.yml): GitHub Sponsors, Liberapay, Ko-fi and PayPal.

## Similar projects

* [tree-api](https://github.com/astrapi69/tree-api) The `ITree<V, T>` interface this library implements
* [tree-kit](https://github.com/astrapi69/tree-kit) TypeScript sibling: immutable nodes, copy-on-write mutation, generator traversal
* [Tree Data Structure Java Library](https://github.com/Scalified/tree) This Library contains
  different implementations of the tree data structures, such as K-ary, binary, expression trees
  etc.
* [Sample tree structure](https://github.com/gt4dev/yet-another-tree-structure) Sample tree
  structure for C# / Java with iterator and search

## Credits

|                                                    **Sonatype Central Portal**                                                    |
|:-----------------------------------------------------------------------------------------------------------------------------------:|
| [![Maven Central](https://img.shields.io/maven-central/v/io.github.astrapi69/gen-tree.svg?style=for-the-badge)](https://central.sonatype.com/artifact/io.github.astrapi69/gen-tree) |
|                     Special thanks to [Sonatype](https://www.sonatype.com) for providing a free maven repository service for open source projects                     |
|                                                                                                     <img width=1000/>                                                                                                      |

|                                                             **codecov.io**                                                              |
|:---------------------------------------------------------------------------------------------------------------------------------------:|
| [![Coverage Status](https://codecov.io/gh/astrapi69/gen-tree/branch/develop/graph/badge.svg)](https://codecov.io/gh/astrapi69/gen-tree) |
|             Special thanks to [codecov.io](https://codecov.io) for providing a free code coverage for open source projects              |
|                                                            <img width=1000/>                                                            |

|                                                           **javadoc.io**                                                            |
|:-----------------------------------------------------------------------------------------------------------------------------------:|
| [![Javadocs](http://www.javadoc.io/badge/io.github.astrapi69/gen-tree.svg)](http://www.javadoc.io/doc/io.github.astrapi69/gen-tree) |
|      Special thanks to [javadoc.io](http://www.javadoc.io) for providing a free javadoc documentation for open source projects      |
|                                                          <img width=1000/>                                                          |

## Git hooks

The repository's git hooks live in `.githooks`: `commit-msg` where present, and `pre-commit`, which refuses a
commit whose files Spotless would format. Activate them once per clone or worktree:

```bash
git config core.hooksPath .githooks
```

## Change log
----------------------

Version 12.1-SNAPSHOT
-------------

CHANGED:

- the javadoc jar holds no web fonts any more, which made it about 4 MB larger; the pages use the fonts of the system

Version 12
-------------

The children of a node keep their order when a tree is stored and rebuilt, and a consumer that declares gen-tree alone
compiles against it. The version needs Java 25, which is why it is a new major version: the public API is the one of 11.1.2.

CHANGED:

- this version needs Java 25, which makes it a new major version; 11.1.2 is the last one for Java 21
- publishing as in the rest of the family (#18): the Central Portal through the nmcp settings plugin, a release
  waiting for the maintainer (USER_MANAGED), the signing subkey through GPG_KEY_ID, a refused upload when only half
  of the key is set, and uploads only from CI, a release only from its RELEASE-* tag
- update of gradle to new version 9.9.4
- update of the dependencies data-api to 5.1 and tree-api to 2.2.1, and of the test dependencies test-object to 9.1,
  testng to 7.13.0 and silly-collection to 30.0
- update of the build tools: lombok to 1.18.48, PIT to 1.31.1, jacoco to 0.8.16, and of the gradle plugins lombok to
  9.8.3, spotless to 8.12.0, version-catalog-update to 1.1.3 and versions to 0.67.0 under its new id
  'io.github.ben-manes.versions'
- each build compares the public API with the last release by japicmp, and a break within a major version fails it
- two builds of the same commit give the same artifacts: the manifest no longer names the build time, the JDK's patch
  level and the operating system, the javadoc pages are written in English whatever the locale of the machine, and
  `.sdkmanrc` names the JDK the build and the workflows use. The local Maven repository is asked only with
  `-PuseMavenLocal`, and the GitHub repository of jobj-contract-verifier no longer, since 5.2 is on Maven Central
- tagRelease refuses a snapshot version, and the README names the steps of a release
- CI runs PIT, with the STRONGER mutator group instead of DEFAULTS, and fails below 95 %: 97.2 % (562 of 578 mutants, PIT 1.31.1 on Java 25). The survivors are triaged in docs/MUTATION_TESTING.md

FIXED:

- a consumer that declares gen-tree alone compiles against it (#22): visitor-pattern, tree-api and data-api, whose types stand in the API (ITreeNode is an ITree and accepts a Visitor, IBaseTreeNode is a GenericIdentifiable), were declared for the runtime only. They have the compile scope now, and the module requires them transitively. A consumer that declared them itself can drop the declaration
- BaseTreeNodeTransformer#toTreeIdNode and #toKeyMap lost the order of the children: their ids were collected in a HashSet, so a tree stored through toKeyMap and rebuilt with getRoot came back with the children in the order of the hash codes, for small numbers the ascending one, wherever a child had been moved to. The ids are in a LinkedHashSet now, in the order of the children
- ITreeNodeHandlerExtensions#getChildIndex (and ITreeNode#getChildIndex, which delegates to it): set the parent of the child it looked up to the given parent tree node, even when that node was not one of its children; a lookup such as root.getChildIndex(grandChild) re-pointed the grand child's parent at the root while its real parent still held it. The child is now only looked up. A TreeNode that equals a child in its value but does not have this parent is therefore no longer found: -1 instead of the child's index

Version 11.1.2
-------------

ADDED:

- integrated PIT mutation testing (info.solidsoft.pitest, TestNG plugin), gradle/mutation-testing.gradle and `make mutation-testing`. Baseline: 66% mutation score, 74% line coverage on mutated classes
- raised jacoco instruction coverage from 59.8% to 99.3% and PIT mutation score from 66% to 98% across the whole module

FIXED:

- SimpleTreeNodeHandlerExtensions#getAllRightSiblings: infinite loop for a node with two or more right siblings (the do-while loop re-read treeNode.getRightSibling() every iteration instead of advancing from currentRightSibling)
- SimpleTreeNodeHandlerExtensions#getChildren: NullPointerException for a node with exactly two children (the do-while loop advanced past the last sibling before checking hasRightSibling())
- SimpleTreeNodeHandlerExtensions#removeChild and #addChild: both were no-ops, since getChildren() rebuilds a fresh, disposable collection on every call rather than returning a live view backed by the leftMostChild/rightSibling pointers; both now unlink/link the child directly in that pointer chain
- SimpleTreeNodeHandlerExtensions#accept (and everything built on it: traverse, findAllByValue, findByValue, contains, containsAll, toList, clearAll): calling it on a non-root node with a right sibling incorrectly pulled in that sibling's entire subtree too; the loop over children and the descent into each child's own subtree are now separated
- LinkedNode#getFirst: returned the node itself instead of walking back to the actual first node when called from the second node of a chain
- BaseTreeNode#sortChildren: collected the sorted children into a natural-ordering TreeSet instead of one backed by childComparator, throwing ClassCastException on a second child instead of sorting (BaseTreeNode does not implement Comparable)

Version 11.1.1
-------------

ADDED:

- new ITreeNode#height(), #lowestCommonAncestor(ITreeNode), #filterTree(Predicate), #cloneSubtree(UnaryOperator) and #reduceTree(Object, BiFunction, TraversalType) default methods, delegating to the ITreeNodeHandlerExtensions counterparts added in 11.1

CHANGED:

- documented the node types, traversal order, the query/transform utilities and BaseTreeNodeTransformer in the README, cross-linked tree-api and tree-kit

Version 11.0
-------------

ADDED:

- new Makefile with build, test, release and publish targets
- new license header file src/main/resources/license-header.txt for the spotless licenseHeaderFile step
- new publishing repository configuration for the Central Portal (releases over the OSSRH staging API, snapshots to central.sonatype.com) with credentials from CENTRAL_USERNAME/CENTRAL_PASSWORD or the gradle properties centralUsername/centralPassword
- new gradle file tagging.gradle with the tagRelease task based on a plain git Exec task
- new foojay-resolver-convention plugin in settings.gradle for automatic JDK provisioning
- new ITreeNodeHandlerExtensions#height(ITreeNode) that returns the greatest distance from a node down to any of its descendants
- new ITreeNodeHandlerExtensions#lowestCommonAncestor(ITreeNode, ITreeNode) that finds the deepest node that is an ancestor of, or equal to, both given nodes
- new ITreeNodeHandlerExtensions#filterTree(ITreeNode, Predicate) that keeps only the descendants matching a predicate and promotes the survivors of a dropped node to the nearest surviving ancestor
- new ITreeNodeHandlerExtensions#cloneSubtree(ITreeNode, UnaryOperator) that creates a deep, independent copy of a subtree from a caller-supplied shallow node copier
- new ITreeNodeHandlerExtensions#reduceTree(ITreeNode, Object, BiFunction, TraversalType) that folds every value in a subtree into a single accumulator in pre- or post-order

FIXED:

- BaseTreeNodeTransformer#toKeyMap/#toKeyBaseTreeNodeMap silently kept the first node on a duplicate id instead of reporting the corrupt id assignment; both now throw IllegalStateException
- BaseTreeNodeTransformer#transform silently turned a node with an unknown parent id into a root, and silently dropped an unknown child id reference; both now throw IllegalStateException
- BaseTreeNodeTransformer#transform did not detect a cycle among the given TreeIdNode objects, which had no root and would loop forever the first time something walked up from one of its members, for instance BaseTreeNode#getRoot(); transform now throws IllegalStateException on a detected cycle

CHANGED:

- update to jdk version 21
- update gradle wrapper to new version 9.7.0
- migrate publishing to Central Portal (in-memory GPG signing from environment variables)
- replace license-gradle-plugin with the spotless licenseHeaderFile step
- replace the grgit gradle plugin with a plain git Exec task for tagRelease, so the configuration cache works without workarounds
- update of dependency lombok to new version 1.18.46
- update of gradle-plugin dependency io.freefair.lombok to new version 9.5.0
- update of gradle-plugin dependency com.diffplug.spotless:spotless-plugin-gradle to new version 8.10.0
- update of gradle-plugin dependency com.github.ben-manes:gradle-versions-plugin to new version 0.61.0
- update of gradle-plugin dependency nl.littlerobots.version-catalog-update to new version 1.1.1
- github-actions workflow: remove obsolete ossrh secrets, update setup-gradle to v4 and codecov-action to v5

Version 10.1
-------------

CHANGED:

- update gradle version to 8.10.2
- update of dependency tree-api to new minor version 2.1
- update of test dependency test-object to new major version 9

Version 10
-------------

ADDED:

- new libs.versions.toml file for new automatic catalog versions update

CHANGED:

- rename of module to new name 'io.github.astrapisixtynine.gen.tree'
- update gradle version to 8.10.1
- update of lombok version to 1.18.34
- update of gradle-plugin dependency 'com.github.ben-manes.versions.gradle.plugin' to new version 0.51.0
- update of gradle-plugin dependency spotless-plugin-gradle to new minor version 7.0.0.BETA2
- update of test dependency silly-collection to new major version 28
- replace of old dependency visitor with new dependency visitor-pattern in major version 7

Version 9
-------------

ADDED:

- new methods 'removeFromParent' in the extension class ITreeNodeHandlerExtensions that removes the parent of a tree node
- new enum TraversalType that provides the different types of traversing a tree

CHANGED:

- update to jdk version 17
- update gradle version to 8.4-rc-2
- update of lombok version to 1.18.30
- update of gradle-plugin dependency 'com.github.ben-manes.versions.gradle.plugin' to new version 0.48.0
- update of gradle-plugin dependency spotless-plugin-gradle to new minor version 6.21.0
- update of test dependency silly-collection to new major version 27

Version 8.4
-------------

ADDED:

- new visitor class FindValuesIBaseTreeNodeVisitor
- new visitor class MaxIndexFinderTreeNodeVisitor
- new method 'isAncestor' in interface ITreeNode created that checks if a given tree node is an ancestor of this tree node
- new method 'isDescendant' in interface ITreeNode created that checks if a given tree node is a descendant of this tree node
- new method 'move' in interface ITreeNode created that moves a given tree node to the given new parent tree node
- new method 'isAncestor' in the extension class ITreeNodeHandlerExtensions that checks if a given tree node is an ancestor of the given tree node
- new method 'isDescendant' in the extension class ITreeNodeHandlerExtensions that checks if a given tree node is a descendant of the given tree node
- new method 'move' in the extension class ITreeNodeHandlerExtensions that moves a given tree node to the given new parent tree node
- new method 'addChild' to insert a child tree node with a specific given index
- new method 'getChildAt' to get an optional of the child tree node with the given index
- new method 'getChildIndex' to the index from the given child tree node

CHANGED:

- update gradle version to 8.3
- update of gradle-plugin dependency spotless-plugin-gradle to new minor version 6.20.0
- update of dependency tree-api to new minor version 1.5

Version 8.3
-------------

ADDED:

- new method 'isChild' in interface ITreeNode created that checks if a given tree node is the child of this tree node
- new method 'isChild' in extension class ITreeNodeHandlerExtensions created that checks if a given tree node is the child of this tree node

CHANGED:

- update of gradle-plugin dependency 'com.github.ben-manes.versions.gradle.plugin' to new version 0.47.0
- update of dependency tree-api to new minor version 1.3

Version 8.2
-------------

ADDED:

- new field childComparator in class BaseTreeNode
- new visitor class MaxIndexFinderTreeNodeVisitor for find the greatest index in the tree
- new visitor class ReindexTreeNodeVisitor for reindex a tree node and the children of it

CHANGED:

- update gradle version to 8.1.1
- update of gradle-plugin dependency spotless-plugin-gradle to new minor version 6.19.0
- update of test dependency silly-collection to new major version 21
- update of test dependency testng to new minor version 7.8.0
- update of test dependency 'com.github.meanbeanlib:meanbean' to new version 3.0.0-M9

Version 8.1
-------------

ADDED:

- new enum class MergeStrategy created for indicate which strategy to take on merge process
- new merge visitor class BaseMergeTreeNodesVisitor with the MergeStrategy and a tree node to merge
- new method in class IBaseTreeNodeHandlerExtensions created for merge optional tree nodes with a given root node
- new method in class IBaseTreeNodeHandlerExtensions created for merge a list of tree nodes with a given root node

CHANGED:

- update of gradle-plugin dependency spotless-plugin-gradle to new minor version 6.13.0
- class MergeTreeNodesVisitor extends now BaseMergeTreeNodesVisitor and use the merge strategy KEEP

Version 8
-------------

ADDED:

- new extension class BaseTreeNodeVisitorHandlerExtensions for visit BaseTreeNode objects

CHANGED:

- moved test-dependency data-api to project dependency and update to new version 4.1
- interface IBaseTreeNode extends now from interface GenericIdentifiable

Version 7.5
-------------

ADDED:

- new method in interface IBaseTreeNode created for find a tree node by id
- new handler class IBaseTreeNodeHandlerExtensions created that provides an implementation of the method findById
- new visitor class MergeTreeNodesVisitor created for merge tree nodes

CHANGED:

- update gradle version to 8.0-rc-1
- update of gradle-plugin dependency spotless-plugin-gradle to new minor version 6.12.1
- update of test dependency silly-collection to new minor version 20.3
- update of test dependency testng to new minor version 7.7.1
- javadoc optimized

Version 7.4
-------------

CHANGED:

- update of dependency tree-api to new minor version 1.2

Version 7.3
-------------

ADDED:

- new dependency tree-api in minor version 1.1

CHANGED:

- move all classes to new base package io.github.astrapi69.gen.tree.*
- move of interface ITree to it own module tree-api

Version 7.2
-------------

ADDED:

- new interface ITree that defines only the abstract methods for the tree and the tree nodes
- new handler extension class TreeNodeVisitorHandlerExtensions created that handles only visitor issues for tree nodes

CHANGED:

- ownership from organization lightblueseas to github user ported

Version 7.1
-------------

ADDED:

- new checks if the parent is a node if adding a child

CHANGED:

- update gradle to new version 7.6
- update of gradle-plugin dependency 'com.github.ben-manes.versions.gradle.plugin' to new version 0.44.0
- update of gradle-plugin dependency 'spotless-plugin-gradle' to new minor version 6.12.0
- update of test dependency silly-collection to new minor version 20.1
- update of test dependency test-object to new minor version 7.2
- update of test dependency data-api to new major version 4
- update of test dependency id-generate to new minor version 1.1
- update of test dependency testng to new minor version 7.7.0

Version 7
-------------

ADDED:

- new module-info.java file with definition of required modules and packages to export
- extracted sections from build.gradle to its own gradle files for clearness

CHANGED:

- update to jdk version 11
- update gradle to new version 7.5.1
- update of lombok version to 1.18.24
- update of gradle-plugin dependency 'spotless-plugin-gradle' to new minor version 6.10.0
- update of gradle-plugin dependency 'grgit-gradle' to new minor version 5.0.0
- moved element classes to test module because there was only for presentation purposes
- replaced obsolete package.html with package-info.java files
- update of dependency visitor to new major version 6
- update of test dependency silly-collection to new major version 20
- update of test dependency test-object to new minor version 7.1
- update of test dependency testng to new patch version 7.6.1
- update of test dependency jobj-contract-verifier to new major version 4

Version 6.1
-------------

ADDED:

- new interface IBaseTreeNode that extends ITreeNode and provides an id field
- new extension class ITreeNodeHandlerExtensions for handling ITreeNode objects
- new extension class SimpleTreeNodeHandlerExtensions for handling SimpleTreeNode objects
- all relevant default methods from interface ITreeNode are now decorated with the new extension class
  ITreeNodeHandlerExtensions

CHANGED:

- rename of TreeNodeTransformer to BaseTreeNodeTransformer
- update of test dependency silly-collections to new minor version 18.1
- generified the concrete subclass in interface ITreeNode
- BaseTreeNode implements now the new interface IBaseTreeNode
- unit tests extended

Version 6
-------------

ADDED:

- new method that gets the root from a map of TreeIdNode objects
- ITreeNode extends now interface Acceptable for accepting Visitor objects
- new default method to interface ITreeNode that add a collection of children
- new visitor class FindValuesBaseTreeNodeVisitor that can find BaseTreeNode with the same value
- new method clearChildren in class BaseTreeNode that removes all children from the tree node
- new method clearAll in class BaseTreeNode that removes all descendants from the tree node
- new method removeChildren in class BaseTreeNode that removes the given collection from the tree node
- new method findAllByValue in class BaseTreeNode that finds all BaseTreeNode objects that have the same value as the
  given value
- new method findByValue in class BaseTreeNode that finds the first occurrence of BaseTreeNode object that have the same
  value as the given value
- new method contains in class BaseTreeNode that checks if the given BaseTreeNode object is a descendant of the tree
  node
- new method containsAll in class BaseTreeNode that checks if the given collection of BaseTreeNode objects are
  descendants of the tree node
- new method clearChildren in class ITreeNode that removes all children from the tree node
- new method clearAll in class ITreeNode that removes all descendants from the tree node
- new method removeChildren in class ITreeNode that removes the given collection from the tree node
- new method findAllByValue in class ITreeNode that finds all ITreeNode objects that have the same value as the given
  value
- new method findByValue in class ITreeNode that finds the first occurrence of ITreeNode object that have the same value
  as the given value
- new method contains in class ITreeNode that checks if the given ITreeNode object is a descendant of the tree node
- new method containsAll in class ITreeNode that checks if the given collection of ITreeNode objects are descendants of
  the tree node

CHANGED:

- update gradle to new version 7.4.2
- moved configuration file for formatting to src/test/resources directory
- removed deprecated interface ILinkedNode
- update of gradle-plugin dependency 'spotless-plugin-gradle' to new minor version 6.4.1
- ITreeNode children from List to more abstract Collection interface
- removed List related methods from interface ITreeNode
- replaced node flag with leaf flag in interface ITreeNode

Version 5.5
-------------

ADDED:

- new generic id field in class SimpleTreeNode
- new class TreeNodeTransformer that transforms between BaseTreeNode to TreeIdNode and back

CHANGED:

- the id field from the BaseTreeNode class has now a generic type
- moved dependency data-api to a test-dependency
- moved dependency id-generate to a test-dependency
- method isNode in the BaseTreeNode class is now public
- rename of class ParentIdTreeNode to TreeIdNode
- tagged interface ILinkedNode as deprecated
- moved LinkedNode to package 'io.github.astrapi69.tree.binary'

Version 5.4
-------------

ADDED:

- new BaseTreeNode class provides the same functionality as TreeNode without implementing an
  interface
- new class ParentIdTreeNode without direct parent reference, but therefore instead an id and
  parentId
- new class SimpleTreeNode that represents the leftmost child to right sibling style

CHANGED:

- update of test dependency test-objects to new major version 6
- moved tree element classes to its own package 'io.github.astrapi69.tree.element'
- moved class GenericBinaryTree to its own package 'io.github.astrapi69.tree.binary'
- removed unused class ChainableTreeNode and the corresponding interface IChainableTreeNode

Version 5.3
-------------

ADDED:

- new abstract class GenericBinaryTree that represents a generic binary tree
- new gradle-plugin dependency of 'com.diffplug.spotless:spotless-plugin-gradle' in version 6.3.0
  for formatting source code
- new gradle-plugin dependency of 'org.ajoberstar.grgit:grgit-gradle' in version 4.4.1 for create
  git release tags
- new workflow github-action for 'Java CI with Gradle' with codecov-action

CHANGED:

- update gradle to new version 7.4
- update of lombok version to 1.18.22
- improve gradle build performance by adding new gradle parameters for caching, parallel, configure
  on demand and file watch
- update of com.github.ben-manes.versions.gradle.plugin to new version 0.42.0
- update of test dependency test-objects version to 5.7
- update of test dependency testng version to 7.5
- update of test dependency jobj-contract-verifier version to 3.5

Version 5.2
-------------

ADDED:

- new class TreeElementNode that creates a TreeNode from a TreeElement

CHANGED:

- update gradle to new version 7.2
- update of test dependency test-objects version to 5.5
- replaced dependency jobject-evaluate with new dependency jobj-contract-verifier in version 3.3

Version 5.1
-------------

ADDED:

- new method that get from a given parent the child with a given index
- new method that get the index from a given child from the given parent

CHANGED:

- added exclude in EqualsAndHashCode for the children field

Version 5
-------------

ADDED:

- gradle as new build system

CHANGED:

- changed project nature from maven to gradle nature
- changed to new package io.github.astrapi69
- removed maven related files
- update of test-objects dependency version to 5.3
- moved interfaces from package ifaces to new appropriate api package

Version 4.12
-------------

ADDED:

- created new tree node IChainableTreeNode
- created new linked node ILinkedNode
- created methods in IChainableTreeNode

* getAllParent
* getChildCount
* getChildren
* getLevel
* toList

- created methods in ILinkedNode

* getNextCount
* getNextLinkedNodes
* getPreviousCount
* getPreviousLinkedNodes
* toList

CHANGED:

- update of parent version to 4.5
- update of test-objects dependency version to 5
- update of jobject-evaluate dependency version to 2.5

Version 4.11
-------------

ADDED:

- new CHANGELOG.md file created
- new eclipse launch scripts created

CHANGED:

- update of parent version to 3.12
- removed unneeded .0 at the end of version
- unit tests extended for improve code coverage
- moved TreeElement from test package to main package

Notable links:
[keep a changelog](http://keepachangelog.com/en/1.0.0/) Don’t let your friends dump git logs into
changelogs

/**
 * The MIT License
 *
 * Copyright (C) 2015 Asterios Raptis
 *
 * Permission is hereby granted, free of charge, to any person obtaining
 * a copy of this software and associated documentation files (the
 * "Software"), to deal in the Software without restriction, including
 * without limitation the rights to use, copy, modify, merge, publish,
 * distribute, sublicense, and/or sell copies of the Software, and to
 * permit persons to whom the Software is furnished to do so, subject to
 * the following conditions:
 *
 * The above copyright notice and this permission notice shall be
 * included in all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND,
 * EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF
 * MERCHANTABILITY, FITNESS FOR A PARTICULAR PURPOSE AND
 * NONINFRINGEMENT. IN NO EVENT SHALL THE AUTHORS OR COPYRIGHT HOLDERS BE
 * LIABLE FOR ANY CLAIM, DAMAGES OR OTHER LIABILITY, WHETHER IN AN ACTION
 * OF CONTRACT, TORT OR OTHERWISE, ARISING FROM, OUT OF OR IN CONNECTION
 * WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE SOFTWARE.
 */
package io.github.astrapi69.gen.tree.consumer;

import static org.testng.Assert.assertEquals;
import static org.testng.Assert.assertNotNull;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaCompiler;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;

import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

/**
 * A consumer that declares gen-tree and nothing else has to be able to compile against its API
 * (#22): the types of visitor-pattern, tree-api and data-api stand in public signatures, so
 * gen-tree has to pass the three on. The compile class path is the one Gradle resolves for such a
 * consumer, handed over by gradle/testing.gradle
 */
public class ConsumerCompilesWithNothingButGenTreeTest
{

	private static final String COUNTS_WITH_A_VISITOR = """
		package consumer;

		import io.github.astrapi69.design.pattern.visitor.Visitor;
		import io.github.astrapi69.gen.tree.TreeNode;

		class Consumer
		{
			int count(TreeNode<String> root)
			{
				int[] count = { 0 };
				Visitor<TreeNode<String>> visitor = node -> count[0]++;
				root.accept(visitor);
				return count[0];
			}
		}
		""";

	private static final String READS_THE_NODE_AS_A_TREE = """
		package consumer;

		import io.github.astrapi69.gen.tree.TreeNode;
		import io.github.astrapi69.tree.api.ITree;

		class Consumer
		{
			int children(TreeNode<String> root)
			{
				ITree<String, TreeNode<String>> tree = root;
				return tree.getChildren().size();
			}
		}
		""";

	private static final String NUMBERS_THE_NODES = """
		package consumer;

		import io.github.astrapi69.data.identifiable.GenericIdentifiable;
		import io.github.astrapi69.data.identifiable.IdGenerator;
		import io.github.astrapi69.gen.tree.BaseTreeNode;
		import io.github.astrapi69.gen.tree.visitor.ReindexTreeNodeVisitor;

		class Consumer
		{
			Long number(BaseTreeNode<String, Long> root, IdGenerator<Long> idGenerator)
			{
				root.accept(new ReindexTreeNodeVisitor<>(idGenerator));
				GenericIdentifiable<Long> identifiable = root;
				return identifiable.getId();
			}
		}
		""";

	private static final String MODULE = """
		module consumer
		{
			requires io.github.astrapisixtynine.gen.tree;
		}
		""";

	/**
	 * A consumer of gen-tree
	 *
	 * @param whatItDoes
	 *            what it does with a tree, and whose types it needs for it; the name of the test
	 *            case
	 * @param source
	 *            its source
	 */
	record Consumer(String whatItDoes, String source) {
		@Override
		public String toString()
		{
			return whatItDoes;
		}
	}

	/**
	 * One consumer for each dependency whose types stand in the API of gen-tree
	 *
	 * @return the consumers
	 */
	@DataProvider(name = "consumers")
	public static Object[] consumers()
	{
		return new Object[] {
				new Consumer("visits a tree (Visitor of visitor-pattern)", COUNTS_WITH_A_VISITOR),
				new Consumer("reads a node as a tree (ITree of tree-api)",
					READS_THE_NODE_AS_A_TREE),
				new Consumer("numbers the nodes (IdGenerator and GenericIdentifiable of data-api)",
					NUMBERS_THE_NODES) };
	}

	/**
	 * The consumer has gen-tree on its class path, with what gen-tree passes on to it
	 *
	 * @param consumer
	 *            the consumer
	 * @throws IOException
	 *             is thrown if the directory for the class files can not be made
	 */
	@Test(dataProvider = "consumers")
	public void aConsumerCompilesOnTheClassPath(final Consumer consumer) throws IOException
	{
		assertEquals(
			errorsOf(consumerClasspath(), "",
				List.of(sourceFile("consumer/Consumer", consumer.source()))),
			"", consumer.whatItDoes());
	}

	/**
	 * The consumer is a module of its own and requires the module of gen-tree alone
	 *
	 * @param consumer
	 *            the consumer
	 * @throws IOException
	 *             is thrown if the directory for the class files can not be made
	 */
	@Test(dataProvider = "consumers")
	public void aConsumerCompilesAsAModule(final Consumer consumer) throws IOException
	{
		assertEquals(
			errorsOf("", consumerClasspath(),
				List.of(sourceFile("module-info", MODULE),
					sourceFile("consumer/Consumer", consumer.source()))),
			"", consumer.whatItDoes());
	}

	private static String consumerClasspath()
	{
		String consumerClasspath = System.getProperty("consumer.compile.classpath");
		assertNotNull(consumerClasspath,
			"the build has to hand over consumer.compile.classpath, see gradle/testing.gradle");
		return consumerClasspath;
	}

	private static String errorsOf(final String classPath, final String modulePath,
		final List<JavaFileObject> sources) throws IOException
	{
		JavaCompiler compiler = ToolProvider.getSystemJavaCompiler();
		DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
		Path classes = Files.createTempDirectory("consumer");
		try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics,
			Locale.ENGLISH, null))
		{
			// both are named, since javac takes the class path of this JVM when it gets none
			compiler.getTask(null, fileManager, diagnostics, List.of("-proc:none", "-d",
				classes.toString(), "--class-path", classPath, "--module-path", modulePath), null,
				sources).call();
		}
		finally
		{
			deleteRecursively(classes);
		}
		List<String> errors = new ArrayList<>();
		for (Diagnostic<? extends JavaFileObject> diagnostic : diagnostics.getDiagnostics())
		{
			if (diagnostic.getKind() == Diagnostic.Kind.ERROR)
			{
				errors.add(diagnostic.getMessage(Locale.ENGLISH));
			}
		}
		return String.join(System.lineSeparator(), errors);
	}

	private static void deleteRecursively(final Path directory) throws IOException
	{
		List<Path> paths;
		try (var walk = Files.walk(directory))
		{
			paths = walk.sorted((left, right) -> right.compareTo(left)).toList();
		}
		for (Path path : paths)
		{
			Files.delete(path);
		}
	}

	private static JavaFileObject sourceFile(final String name, final String source)
	{
		return new SimpleJavaFileObject(URI.create("string:///" + name + ".java"),
			JavaFileObject.Kind.SOURCE)
		{
			@Override
			public CharSequence getCharContent(final boolean ignoreEncodingErrors)
			{
				return source;
			}
		};
	}
}

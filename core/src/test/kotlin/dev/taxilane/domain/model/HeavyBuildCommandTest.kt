package dev.taxilane.domain.model

import kotlin.test.Test
import kotlin.test.assertEquals

class HeavyBuildCommandTest {

    private fun flagged(command: String) = HeavyBuildCommand.unwrappedBuilds(command)

    @Test
    fun `heavy builds of every tool are flagged`() {
        assertEquals(listOf("./gradlew test koverVerify"), flagged("./gradlew test koverVerify"))
        assertEquals(listOf("gradle build"), flagged("gradle build"))
        assertEquals(listOf("mvn -q verify"), flagged("mvn -q verify"))
        assertEquals(listOf("./mvnw package"), flagged("./mvnw package"))
        assertEquals(listOf("xcodebuild -scheme App test"), flagged("xcodebuild -scheme App test"))
        assertEquals(listOf("swift build"), flagged("swift build"))
        assertEquals(listOf("swift -v test"), flagged("swift -v test"))
        assertEquals(listOf("./gradlew"), flagged("./gradlew"))
    }

    @Test
    fun `only the build segment of a compound command is flagged`() {
        assertEquals(listOf("mvn -q verify"), flagged("cd app && mvn -q verify"))
        assertEquals(
            listOf("./gradlew koverVerify"),
            flagged("taxilane build run -- ./gradlew test && ./gradlew koverVerify | tail -5"),
        )
        assertEquals(listOf("./gradlew test"), flagged("(./gradlew test)"))
    }

    @Test
    fun `launchers, assignments, paths, quotes and Windows suffixes are seen through`() {
        assertEquals(listOf("JAVA_HOME=/opt/jdk time nice ./gradlew test"), flagged("JAVA_HOME=/opt/jdk time nice ./gradlew test"))
        assertEquals(listOf("env nohup command exec /usr/local/bin/mvn install"), flagged("env nohup command exec /usr/local/bin/mvn install"))
        assertEquals(listOf("\"./gradlew\" 'test'"), flagged("\"./gradlew\" 'test'"))
        assertEquals(listOf("gradlew.bat build"), flagged("gradlew.bat build"))
        assertEquals(listOf("C:\\tools\\mvn.cmd package"), flagged("C:\\tools\\mvn.cmd package"))
        assertEquals(listOf("GRADLEW.EXE build"), flagged("GRADLEW.EXE build"))
    }

    @Test
    fun `wrapped builds aren't flagged`() {
        assertEquals(emptyList(), flagged("taxilane build run -- xcodebuild -scheme App test"))
        assertEquals(emptyList(), flagged("FOO=1 taxilane build run --wait-timeout 5 -- ./gradlew test"))
    }

    @Test
    fun `light invocations aren't flagged`() {
        listOf(
            "./gradlew --stop",
            "./gradlew --status",
            "gradle --version",
            "gradle -v",
            "./gradlew help",
            "./gradlew -q tasks help",
            "mvn --version",
            "./mvnw -v",
            "xcodebuild -version",
            "xcodebuild -list",
            "xcodebuild -showsdks",
            "xcodebuild -showdestinations -scheme App",
            "xcodebuild -showBuildSettings",
            "swift package resolve",
            "swift --version",
        ).forEach { assertEquals(emptyList(), flagged(it), it) }
    }

    @Test
    fun `commands that only mention a tool aren't flagged`() {
        assertEquals(emptyList(), flagged("grep -r gradle docs"))
        assertEquals(emptyList(), flagged("echo xcodebuild"))
        assertEquals(emptyList(), flagged("cat build.gradle.kts"))
        assertEquals(emptyList(), flagged("FOO=1"))
        assertEquals(emptyList(), flagged(""))
        assertEquals(emptyList(), flagged("time"))
    }

    @Test
    fun `separators inside quotes don't start a command`() {
        assertEquals(emptyList(), flagged("grep -nE \"mvnw|gradle\" README.md"))
        assertEquals(emptyList(), flagged("grep -nE 'mvn|gradle' README.md"))
        assertEquals(emptyList(), flagged("gh pr create --title Fix --body 'Run `./mvnw test` to check.'"))
        assertEquals(emptyList(), flagged("git commit -m \"Fix\n\nmvn verify passes\""))
        assertEquals(emptyList(), flagged("echo \"say \\\"; ./gradlew test\\\"\""))
        assertEquals(emptyList(), flagged("echo a\\;./gradlew test"))
        assertEquals(emptyList(), flagged("echo \"(./gradlew test)\""))
    }

    @Test
    fun `heredoc bodies aren't read as commands`() {
        assertEquals(emptyList(), flagged("git commit -F - <<'EOF'\nFix\n\n./gradlew test passes\nEOF"))
        assertEquals(emptyList(), flagged("gh pr create --body \"\$(cat <<'EOF'\nRun ./mvnw verify\nEOF\n)\""))
        assertEquals(emptyList(), flagged("cat <<EOF > notes.md\n./mvnw verify\nEOF"))
        assertEquals(emptyList(), flagged("cat <<-\"END\"\n\t./gradlew build\n\tEND"))
        assertEquals(emptyList(), flagged("cat <<EOF\n./gradlew build"))
        assertEquals(listOf("./gradlew test"), flagged("cat <<EOF\nnotes\nEOF\n./gradlew test"))
    }

    @Test
    fun `builds next to quoted text are still flagged`() {
        assertEquals(listOf("./mvnw verify"), flagged("echo \"a;b\" && ./mvnw verify"))
        assertEquals(listOf("./gradlew test"), flagged("echo 'x|y' | true; ./gradlew test"))
        assertEquals(listOf("./gradlew build"), flagged("echo \$(./gradlew build)"))
        assertEquals(listOf("./gradlew build"), flagged("echo `./gradlew build`"))
        assertEquals(listOf("mvn verify"), flagged("cd app || exit 1\nmvn verify"))
        assertEquals(listOf("./mvnw test"), flagged("gh pr create --body \"Result: `./mvnw test`\""))
        assertEquals(listOf("./gradlew -q properties"), flagged("echo \"version \$(./gradlew -q properties)\""))
        assertEquals(listOf("./gradlew test"), flagged("# don't run in parallel\n./gradlew test"))
        assertEquals(listOf("./gradlew test"), flagged("echo \$((1<<4))\n./gradlew test"))
        assertEquals(listOf("do ./gradlew :\$m:test"), flagged("for m in a b; do ./gradlew :\$m:test; done"))
        assertEquals(listOf("{ ./mvnw verify"), flagged("{ ./mvnw verify; }"))
        assertEquals(listOf("then mvn verify"), flagged("if true; then mvn verify; fi"))
        assertEquals(listOf("./gradlew test"), flagged("cat <<EOF\r\nnotes\r\nEOF\r\n./gradlew test"))
        assertEquals(listOf("FOO=\"a b\" ./gradlew test"), flagged("FOO=\"a b\" ./gradlew test"))
    }
}

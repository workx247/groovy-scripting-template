#!/usr/bin/env groovy
package com.example.script

@Grab('info.picocli:picocli:4.7.6')

import groovy.transform.CompileStatic
import groovy.transform.TypeChecked
import groovy.transform.CompileDynamic
import picocli.CommandLine
import picocli.CommandLine.Command
import picocli.CommandLine.Option
import picocli.CommandLine.Parameters

import java.nio.file.DirectoryStream
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.Paths
import java.nio.file.attribute.BasicFileAttributes
import java.nio.file.attribute.PosixFileAttributes
import java.nio.file.attribute.PosixFilePermissions
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.Callable

/**
 * Ls.groovy — a simple script demonstrating
 * the java file API.
 *
 * build: mvn clean install
 * run: java -Dgroovy.grape.enable=false -jar target/groovy-uberjar-1.0-SNAPSHOT-all.jar
 *
 * Or use the green ▶ button in IntelliJ (need to set -Dgroovy.grape.enable=false as well).
 */
@CompileStatic
//@TypeChecked
//@CompileDynamic
@Command(
        name = 'ls',
        description = 'A small ls clone supporting -l and -h.'
)
class Ls implements Callable<Integer> {

    private static final DateTimeFormatter TS_FMT =
            DateTimeFormatter.ofPattern('yyyy-MM-dd HH:mm')

    /**
     * Declaring usageHelp = true tells picocli that this option should
     * print the help message and exit, exactly like mixinStandardHelpOptions
     * does — but here we only bind it to --help (no -h short form),
     * so -h stays free for human-readable output.
     */
    @Option(names = '--help', usageHelp = true,
            description = 'Show this help message and exit.')
    boolean helpRequested

    @Option(names = '-l', description = 'Use a long listing format.')
    boolean longFormat

    /**
     * Two names for the same flag: the short -h (familiar to ls users)
     * and the long --human-readable (self-documenting for scripts).
     * Picocli treats them as identical; either form sets humanReadable = true.
     */
    @Option(names = ['-h', '--human-readable'],
            description = 'With -l, print sizes in human readable format.')
    boolean humanReadable

    @Option(names = '-a', description = 'With -l, print hidden files as well.')
    boolean printHidden

    @Parameters(
            arity = '0..*',
            paramLabel = 'PATH',
            description = 'Files or directories to list. Defaults to current directory.'
    )
    List<Path> paths = []

    def static printErr(obj) {
        System.err.println(obj)
    }

    @Override
    Integer call() {
        if (humanReadable && !longFormat) {
            printErr("ls: option '-h' only makes sense together with '-l'")
            return 2
        }

        List<Path> targets = paths ?: [Paths.get('.')]

        boolean multiple = targets.size() > 1
        boolean hadError = false

        targets.eachWithIndex { Path target, int i ->
            if (multiple) {
                if (i > 0) {
                    println()
                }
                println("${target}:")
            }

            try {
                if (!Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                    printErr("ls: cannot access '${target}': No such file or directory")
                    hadError = true
                    return // return from closure
                }

                if (Files.isDirectory(target, LinkOption.NOFOLLOW_LINKS)) {
                    listDirectory(target)
                } else {
                    printEntry(target)
                }
            } catch (Exception e) {
                printErr("ls: cannot access '${target}': ${e.message}")
                hadError = true
            }
        }

        return hadError ? 1 : 0
    }

    private void listDirectory(Path dir) throws IOException {
        List<Path> entries = []

        // opposing unix' ls, this does not list '.' and '..' as entries
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir)) {
            stream.findAll { Path path ->
                printHidden || !path.fileName.toString().startsWith('.')
            }.each { entries.add(it as Path) }
        }

        // sort by filename
        entries.sort { it.fileName }
        entries.each { printEntry(it) }
    }

    private void printEntry(Path path) {
        // taking care of '/'
        def displayName = path.fileName ?: path
        if (!longFormat) {
            println(displayName)
            return
        }

        BasicFileAttributes attrs =
                Files.readAttributes(path, BasicFileAttributes, LinkOption.NOFOLLOW_LINKS)

        String typeChar = fileTypeChar(attrs)
        String perms = permissionString(path)
        String sizeText = humanReadable ? humanSize(attrs.size()) : String.valueOf(attrs.size())
        String modified = TS_FMT.format(
                LocalDateTime.ofInstant(attrs.lastModifiedTime().toInstant(), ZoneId.systemDefault())
        )

        String name = displayName
        if (Files.isSymbolicLink(path)) {
            try {
                name += " -> ${Files.readSymbolicLink(path)}"
            } catch (Exception ignored) {
            }
        }

        println("${typeChar}${perms} ${sizeText.padLeft(12)} ${modified} ${name}")
    }

    private static String fileTypeChar(BasicFileAttributes attrs) {
        if (attrs.directory) return 'd'
        if (attrs.symbolicLink) return 'l'
        if (attrs.regularFile) return '-'

        return '?'
    }

    private static String permissionString(Path path) {
        try {
            PosixFileAttributes attrs =
                    Files.readAttributes(path, PosixFileAttributes, LinkOption.NOFOLLOW_LINKS)
            return PosixFilePermissions.toString(attrs.permissions())
        } catch (UnsupportedOperationException ignored) {
            return '-' * 9
        }
    }

    private static String humanSize(long bytes) {
        if (bytes < 1024) return "${bytes}B"

        final String[] units = ['K', 'M', 'G', 'T', 'P', 'E']
        BigDecimal value = (BigDecimal) bytes
        int unit = -1

        while (value >= 1024 && unit < units.length - 1) {
            value /= 1024
            unit++
        }

        return value >= 10
                  ? sprintf('%.0f%s', [value, units[unit]])
                  : sprintf('"%.1f%s', [value, units[unit]])
    }

    static void main(String[] args) {
        System.exit(new CommandLine(new Ls()).execute(args))
    }
}

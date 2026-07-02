/*
 * codenarc-script-rules.groovy
 *
 * Extends the shared rules with relaxations that are appropriate for
 * standalone CLI scripts but would be too permissive for library code:
 *
 *   - LineLength        : picocli annotations and long format strings make
 *                         80-char lines impractical in CLI code.
 *   - SystemErrPrint    : scripts write diagnostics to stderr by design.
 *   - CatchException    : scripts often need a top-level catch-all to print a
 *                         friendly error instead of a stack trace.
 *   - IfStatementCouldBeTernary : multi-branch early-return chains (like a
 *                         fileTypeChar dispatcher) are sometimes clearer as if/return
 *                         than as a nested ternary.
 *   - SystemExit        : scripts are entry points; calling System.exit() is
 *                         the correct way to propagate an exit code to the shell.
 *
 * Full rule index: https://codenarc.org/codenarc-rule-index.html
 *
 * STRATEGY: blacklist (same as codenarc-script-rules.groovy)
 * All rules from each included category are ACTIVE by default.
 * Rules that do not apply are disabled inline.
 *
 * TO DISABLE A RULE:    add it inside the ruleset() closure: RuleName { enabled = false }
 * TO CONFIGURE A RULE:  same place:                          RuleName { someProperty = value }
 */

ruleset {

    description 'CodeNarc rules for the scripts module'

    // Skipped categories:
    //   grails.xml  — not a Grails project
    //   jenkins.xml — not a Jenkins pipeline project
    //   jdbc.xml    — not using JDBC directly; add if that changes

    ruleset('rulesets/basic.xml')

    ruleset('rulesets/braces.xml') {}

    ruleset('rulesets/comments.xml') {}

    ruleset('rulesets/concurrency.xml')

    ruleset('rulesets/convention.xml') {

        NoDef {
            // `def` is a first-class Groovy feature, not a shortcut to avoid.
            // Disabling lets you write idiomatic dynamic Groovy freely.
            // Re-enable if you want to practise fully-typed / @CompileStatic code.
            enabled = false
        }
        VariableTypeRequired {
            // `def x = 42` is idiomatic Groovy; explicit types are optional.
            enabled = false
        }
        IfStatementCouldBeTernary {
            // Multi-branch early-return chains (e.g. a type-char dispatcher)
            // are clearer as sequential if/return than as nested ternaries.
            enabled = false
        }
        ImplicitClosureParameter {
            // `it` is a perfectly good name for the implicit closure parameter in
            // short closures; enforcing an explicit name adds noise without
            // improving readability.
            enabled = false
        }
        StaticMethodsBeforeInstanceMethods {
            // CLI entry points (picocli Callable) read best with the entry
            // points up top -- `call()` then `main()` -- and the static library
            // helpers below. That deliberate layout interleaves static and
            // instance methods; enforcing static-first would hurt readability.
            enabled = false
        }

    }

    ruleset('rulesets/design.xml') {

        BuilderMethodWithSideEffects {
            // this is good for architecturally clean code,
            // not necessary for smaller projects:
            enabled = false
        }
        Instanceof {
            // OK for smaller projects and scripts.
            enabled = false
        }

    }

    ruleset('rulesets/dry.xml') {

        DuplicateNumberLiteral {
            // Flags using `0` twice, `1` twice, etc. The signal-to-noise ratio
            // is very low — common literals appear everywhere for unrelated reasons,
            // e.g. 'return 0' for unix returns.
            enabled = false
        }
        DuplicateStringLiteral {
            // Flags the same string value appearing more than once.
            ignoreStrings = '''UTF-8,utf-8,utf8,UTF8,latin1,iso-8859-1,ISO8859_1,ascii,US-ASCII,cp1252,windows-1252,---,---\n,--- , ---'''
            duplicateStringMinimumLength = 4
            enabled = true
        }
        DuplicateListLiteral {
            // Painful in scripts, e.g. non-null initialization of a list...
            // Flags `[]` or `[1, 2]` used in two places.
            enabled = false
        }
        DuplicateMapLiteral {
            // same reasoning as for DuplicateListLiteral
            // Flags `[:]` or `[a: 1]` used in two places.
            enabled = false
        }

    }

    ruleset('rulesets/enhanced.xml')

    ruleset('rulesets/exceptions.xml') {

        CatchException {
            // Scripts need a top-level catch-all to print a friendly error
            // message to stderr instead of dumping a raw stack trace.
            enabled = false
        }
        ThrowRuntimeException {
            // ok for scripts
            enabled = false
        }

    }

    ruleset('rulesets/formatting.xml') {

        SpaceAroundMapEntryColon {
            // Default insists on tight `key:value`. We prefer the idiomatic
            // Groovy `key: value` style: no space before the colon, one space
            // after. Relax the after-colon regex to allow whitespace.
            characterAfterColonRegex = /\s/
        }
        LineLength {
            // picocli annotations, format strings, and error messages make
            // 80-char lines impractical in CLI script code. Disabled entirely
            // rather than bumped to a higher limit, since scripts are not
            // library code and line length is not a readability concern here.
            enabled = false
        }
        ClassStartsWithBlankLine {
            // Subjective style preference; conflicts with many formatter defaults.
            enabled = true
        }
        ClassEndsWithBlankLine {
            // daa does not like this
            blankLineRequired = false
        }
        BlockStartsWithBlankLine {
            // Same reasoning as ClassStartsWithBlankLine.
            enabled = false
        }
        BlockEndsWithBlankLine {
            // Same reasoning as ClassStartsWithBlankLine.
            enabled = false
        }

    }

    ruleset('rulesets/generic.xml') {

        // All generic rules require project-specific configuration to do anything
        // useful (e.g. a regex to forbid, or a class name to disallow).
        // Enable and configure them when you have a concrete need.
        StatelessClass          { enabled = false }  // needs: which classes must be stateless
        IllegalClassMember      { enabled = false }  // needs: which member pattern to forbid
        IllegalPackageReference { enabled = false }  // needs: which package to forbid
        IllegalRegex            { enabled = false }  // needs: the regex to forbid
        IllegalString           { enabled = false }  // needs: the string to forbid
        IllegalSubclass         { enabled = false }  // needs: which superclass to forbid
        RequiredRegex           { enabled = false }  // needs: the regex that must be present
        RequiredString          { enabled = false }  // needs: the string that must be present

    }

    ruleset('rulesets/groovyism.xml')

    ruleset('rulesets/imports.xml')

    ruleset('rulesets/junit.xml')       // silent until you write JUnit tests

    ruleset('rulesets/logging.xml') {

        Println {
            // `println` is the normal way to produce output in a Groovy learning
            // project and in scripts. A production app should use a proper logger,
            // but flagging every println here would be pure noise.
            enabled = false
        }
        SystemErrPrint {
            // Scripts write diagnostics to stderr by design; this is the correct
            // pattern for CLI tools (stderr for errors, stdout for output).
            enabled = false
        }

    }

    ruleset('rulesets/naming.xml') {
        FactoryMethodName {
            // another architectural thing that makes
            // sense in libs, not in scripts:
            enabled = false
        }
    }

    ruleset('rulesets/security.xml') {

        JavaIoPackageAccess {
            // not relevant in dirty scripts
            enabled = false
        }
        SystemExit {
            // Scripts are entry points; System.exit() is the correct mechanism
            // for propagating an exit code to the calling shell.
            enabled = false
        }

    }

    ruleset('rulesets/serialization.xml')

    ruleset('rulesets/size.xml')

    ruleset('rulesets/unnecessary.xml') {

        UnnecessaryReturnKeyword {
            // Explicit `return` is redundant in Groovy (last expression is
            // returned implicitly), but it aids readability — especially when
            // learning — by making the intent unmistakable.
            enabled = false
        }

    }

    ruleset('rulesets/unused.xml')

}

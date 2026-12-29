# #80 Make the version check architecture rule work with the Eclipse compiler

Issue: https://github.com/BaburSomer/vyctus/issues/80

## Findings (master 11defd3)
- R7 (`ArchitectureRules.SERVICE_CHANGES_CHECK_VERSION`, #70) asks for a call of `VersionCheck.requireCurrent` in every
  `update` and `patchByOid` of a service implementation. Most services make this call inside a lambda.
- javac names the method of a lambda `lambda$update$0`; ArchUnit 1.5.1 counts its calls for `update`. The Eclipse compiler
  names it `lambda$0`; ArchUnit keeps it as a method of its own, without a link to `update`.
- Reproduced on 2026-12-29 with ecj from Maven Central: main code, fixtures and architecture tests compiled with it.

## Design
- When `update` or `patchByOid` has no direct call, the rule counts the methods named `lambda$<number>` of the same class
  that make the call: there must be at least as many as `update` and `patchByOid` methods without a direct call. javac never gives a lambda such a name, so with Maven and CI the rule stays as strict as before.
- Limit: in Eclipse the rule cannot tell which method a lambda belongs to. When one of the two methods misses the check,
  the IDE reports both; Maven and CI report the right one.
- Not chosen: moving the check out of the lambdas of five services, only to suit a test.

## Test cases
- `ArchitectureRulesTest.shouldAllowVersionCheckInLambdaOfEclipseCompiler` with the fixture
  `archfixture/r7/eclipse/.../EclipseLambdaServiceImpl`: a method written by hand with the name `lambda$0`, so that the
  case is also tested under Maven.
- `ArchitectureRulesTest.shouldRejectMissingVersionCheckInOneOfTwoLambdasOfEclipseCompiler` with the fixture
  `archfixture/r7/eclipsebad/.../EclipseHalfCheckedServiceImpl`.
- Manual check: all architecture tests on classes compiled with ecj.

## Steps (each RED and GREEN a separate commit)
1. `RED/GREEN test condition for ARCHITECTURE version check in Eclipse lambdas - #80`
2. `RED/GREEN test condition for ARCHITECTURE missing check in Eclipse lambdas - #80` (automated review, run 1): the first
   version accepted the check of any lambda for both methods. The GREEN commit closes the issue.

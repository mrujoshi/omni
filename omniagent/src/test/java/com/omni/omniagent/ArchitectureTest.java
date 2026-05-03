package com.omni.omniagent;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;

import com.tngtech.archunit.junit.AnalyzeClasses;
import com.tngtech.archunit.junit.ArchTest;
import com.tngtech.archunit.lang.ArchRule;

@AnalyzeClasses(packages = "com.omni.omniagent")
public class ArchitectureTest {

  @ArchTest
  static final ArchRule domain_should_not_access_infrastructure =
      noClasses()
          .that()
          .resideInAPackage("..domain..")
          .should()
          .accessClassesThat()
          .resideInAPackage("..infrastructure..");

  @ArchTest
  static final ArchRule domain_should_not_access_application =
      noClasses()
          .that()
          .resideInAPackage("..domain..")
          .should()
          .accessClassesThat()
          .resideInAPackage("..application..");
}

# Petclinic Jenkins Shared Library pilot handoff

This bundle contains:

1. `petclinic-jenkins-shared-library/` — a local Shared Library implementation draft.
2. `spring-petclinic-microservices-main/jenkins/visits-service/Jenkinsfile` — the pilot Jenkinsfile replacement for Visits Service.

## Apply locally

- Extract `petclinic-jenkins-shared-library/` into its own local Git repository.
- Copy the supplied Visits Jenkinsfile over the same path in a separate working copy of the application repository.
- Keep the library reference pinned to `feature/jenkins-shared-library-refactor` until the library PR is reviewed and merged.
- Do not run the current `scripts/gen-jenkinsfiles.sh` while the Visits pilot is in place: its existing template would overwrite the Visits Jenkinsfile. Updating the generator is deferred until the remaining six services are migrated.

## Validation status

- Static source-contract checks passed for the retained Maven, Trivy, Docker, ECR, EKS, rollback, notification and parameter behaviours.
- A byte comparison confirmed all 486 other original archive files were unchanged in the working copy.
- Groovy, Gradle, Jenkins Declarative linter, JenkinsPipelineUnit, Maven, AWS, ECR, EKS and deployment execution were not run in this environment. The container does not have Groovy/Gradle installed, and no Jenkins/AWS environment was accessed.
- `test/groovy/InitializeAwsContextTest.groovy` is a mocked JenkinsPipelineUnit test draft; it has not yet been executed.

No changes were pushed to GitHub. No Terraform or AWS infrastructure operation was run.

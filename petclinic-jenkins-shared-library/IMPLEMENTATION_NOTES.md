# Pilot implementation notes

- The application working copy changes only `jenkins/visits-service/Jenkinsfile`.
- The other six service Jenkinsfiles, both templates, and `scripts/gen-jenkinsfiles.sh` remain unchanged in this pilot.
- Do not run the current generator after migrating Visits: it would regenerate the old template-based Jenkinsfile and overwrite the pilot entry point. Updating the generator is part of the later all-services migration, not this one-service pilot.
- AWS account discovery was moved out of the Declarative `environment` block into `initializeAwsContext()`, called from the normal Prepare stage and the manual rollback stage. It still uses the EC2 instance profile and the same `sts get-caller-identity` command.
- No credentials, Terraform, AWS infrastructure, application source, Dockerfile, Kubernetes manifests, or deployment scripts were changed.

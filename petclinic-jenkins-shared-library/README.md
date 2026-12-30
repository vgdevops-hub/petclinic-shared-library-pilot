# Petclinic Jenkins Shared Library

Centralized Declarative Pipeline implementation for the Petclinic microservices.

## Local development

- Library name in Jenkins: `petclinic-shared-library`
- Development branch: `feature/jenkins-shared-library-refactor`
- The library is loaded explicitly by each application Jenkinsfile.
- The library preserves the existing EC2 instance-profile AWS authentication model.

## Service entry point

```groovy
@Library('petclinic-shared-library@feature/jenkins-shared-library-refactor') _

petclinicPipeline(
    service: 'visits-service',
    module: 'spring-petclinic-visits-service',
    port: '8082'
)
```

## Important

This library has only been prepared for local review. It has not been published to GitHub or configured in Jenkins. No Jenkins, AWS, ECR, EKS or Terraform operation has been executed.

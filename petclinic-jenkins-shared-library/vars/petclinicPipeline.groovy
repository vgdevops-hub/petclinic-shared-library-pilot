/**
 * Central Declarative Pipeline for the Petclinic microservices.
 * Service-specific values are supplied by the calling Jenkinsfile.
 */
def call(Map config = [:]) {
    def service = config.service?.toString()?.trim()
    def module = config.module?.toString()?.trim()
    def port = config.port?.toString()?.trim()

    if (!service || !module || !port) {
        error('petclinicPipeline requires non-empty service, module and port values')
    }

    pipeline {
        agent any

        options {
            timestamps()
            disableConcurrentBuilds()
            buildDiscarder(logRotator(numToKeepStr: '15'))
            timeout(time: 40, unit: 'MINUTES')
        }

        parameters {
            booleanParam(name: 'ROLLBACK_ONLY', defaultValue: false,
                description: 'Skip build/deploy. Roll the running Deployment back (no rebuild, no new image).')
            string(name: 'ROLLBACK_REVISION', defaultValue: '',
                description: 'Optional: revision number from kubectl rollout history. Empty = previous revision.')
            booleanParam(name: 'DRILL_BAD_DEPLOY', defaultValue: false,
                description: 'FAILURE DRILL: deploy a non-existent image tag to prove automatic rollback and the failure email. Leave off normally.')
        }

        environment {
            SERVICE = "${service}"
            SERVICE_PORT = "${port}"
            MODULE = "${module}"
            AWS_REGION = 'ap-south-1'
            EKS_CLUSTER = 'petclinic-eks'
            K8S_NAMESPACE = 'petclinic'
            TRIVY_CACHE_DIR = '/var/lib/jenkins/.cache/trivy'
            DEPLOY_ENABLED = 'true'
        }

        stages {
            stage('Detect changes') {
                when { not { expression { params.ROLLBACK_ONLY } } }
                steps {
                    script {
                        env.RUN_SERVICE = detectServiceChanges().toString()
                        echo "Run ${env.SERVICE} pipeline: ${env.RUN_SERVICE}"
                    }
                }
            }

            stage('Service pipeline') {
                when {
                    allOf {
                        not { expression { params.ROLLBACK_ONLY } }
                        expression { env.RUN_SERVICE == 'true' }
                    }
                }
                stages {
                    stage('Prepare') {
                        steps {
                            script {
                                initializeAwsContext()
                                env.BUILD_RAN = 'true'
                                env.SHORT_SHA = sh(returnStdout: true, script: 'git rev-parse --short=7 HEAD').trim()
                                env.IMAGE_TAG = "${env.BUILD_NUMBER}-${env.SHORT_SHA}"
                                env.IMAGE_URI = "${env.ECR_REGISTRY}/${env.ECR_REPO}:${env.IMAGE_TAG}"
                                echo "Image will be ${env.IMAGE_URI}"
                            }
                        }
                    }

                    stage('Build & Unit Test') {
                        steps { buildApplication() }
                        post {
                            always {
                                junit allowEmptyResults: true,
                                    testResults: "${env.MODULE}/target/surefire-reports/*.xml"
                            }
                        }
                    }

                    stage('Trivy: dependencies') {
                        steps { scanDependencies() }
                    }

                    stage('Docker build') {
                        steps { buildDockerImage() }
                    }

                    stage('Trivy: image') {
                        steps { scanDockerImage() }
                        post {
                            always {
                                archiveArtifacts artifacts: 'trivy-*.txt', allowEmptyArchive: true
                            }
                        }
                    }

                    stage('Push to ECR') {
                        when { branch 'main' }
                        steps { pushImageToEcr() }
                    }

                    stage('Deploy & Verify') {
                        when {
                            allOf {
                                branch 'main'
                                expression { env.DEPLOY_ENABLED == 'true' }
                            }
                        }
                        steps {
                            script { deployAndVerify() }
                        }
                    }
                }
            }

            stage('Rollback only') {
                when { expression { params.ROLLBACK_ONLY } }
                steps {
                    script {
                        initializeAwsContext()
                        env.BUILD_RAN = 'true'
                        rollbackDeployment()
                        env.ROLLED_BACK = 'true'
                    }
                }
            }
        }

        post {
            success { script { sendNotification('SUCCESS') } }
            failure { script { sendNotification('FAILED') } }
            always {
                sh 'if [ -n "${IMAGE_URI:-}" ]; then docker rmi "$IMAGE_URI" || true; fi'
                deleteDir()
            }
        }
    }
}

/** Resolve the AWS account at runtime using the existing EC2 instance profile. */
def call() {
    env.AWS_ACCOUNT = sh(returnStdout: true,
        script: 'aws sts get-caller-identity --query Account --output text').trim()
    env.ECR_REGISTRY = "${env.AWS_ACCOUNT}.dkr.ecr.${env.AWS_REGION}.amazonaws.com"
    env.ECR_REPO = "petclinic/${env.SERVICE}"
    env.SNS_TOPIC_ARN = "arn:aws:sns:${env.AWS_REGION}:${env.AWS_ACCOUNT}:petclinic-ci-notifications"
}

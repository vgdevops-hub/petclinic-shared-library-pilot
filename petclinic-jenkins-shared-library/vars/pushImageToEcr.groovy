/** Authenticate with the instance profile and publish the immutable image. */
def call() {
    sh '''
      aws ecr get-login-password --region "$AWS_REGION" \\
        | docker login --username AWS --password-stdin "$ECR_REGISTRY"
      docker push "$IMAGE_URI"
    '''
}

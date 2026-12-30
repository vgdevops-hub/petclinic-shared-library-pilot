/** Build using the repository Dockerfile and the module target directory. */
def call() {
    sh '''
      JAR="$(ls "$MODULE"/target/*.jar | head -n1)"
      docker build --pull --platform linux/amd64 \\
        -f docker/Dockerfile \\
        --build-arg ARTIFACT_NAME="$(basename "$JAR" .jar)" \\
        --build-arg EXPOSED_PORT="$SERVICE_PORT" \\
        --label org.opencontainers.image.revision="$SHORT_SHA" \\
        -t "$IMAGE_URI" "$MODULE/target"
    '''
}

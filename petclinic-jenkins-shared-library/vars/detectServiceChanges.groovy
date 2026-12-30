/** Return whether this service should run, preserving the original branch/PR rules. */
def call() {
    def manual = currentBuild.getBuildCauses('hudson.model.Cause$UserIdCause') ? true : false
    def run = manual
    if (!manual) {
        def range = 'HEAD~1 HEAD'
        if (env.CHANGE_TARGET) {
            sh 'git fetch --no-tags origin "+refs/heads/$CHANGE_TARGET:refs/remotes/origin/$CHANGE_TARGET"'
            range = "origin/${env.CHANGE_TARGET}...HEAD"
        }
        def output = sh(returnStdout: true, script: "git diff --name-only ${range}").trim()
        def files = output ? output.split('\\n') as List : []
        echo "Changed files:\n${files.join('\n')}"
        run = files.any { it == 'pom.xml' || it.startsWith('docker/') || it.startsWith("${env.MODULE}/") || it.startsWith("jenkins/${env.SERVICE}/") }
    }
    return run
}

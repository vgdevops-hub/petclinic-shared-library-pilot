/** Publish the original SNS notification, preserving suppression rules. */
def call(String status) {
    if (env.BUILD_RAN != 'true') { return }
    if (status == 'SUCCESS' && env.BRANCH_NAME != 'main' && !params.ROLLBACK_ONLY) { return }
    def rolled = (env.ROLLED_BACK == 'true') ? ' | ROLLED BACK to previous revision' : ''
    def skipped = (env.DEPLOY_SKIPPED == 'true') ? ' | deploy skipped (cluster not running)' : ''
    def msg = "${status}: ${env.SERVICE} build #${env.BUILD_NUMBER} on ${env.BRANCH_NAME}" +
        "\nimage: ${env.IMAGE_URI ?: 'n/a'}${rolled}${skipped}\n${env.BUILD_URL}"
    withEnv(["MSG=${msg}", "SUBJ=Jenkins ${status}: ${env.SERVICE} #${env.BUILD_NUMBER}"]) {
        sh 'aws sns publish --region "$AWS_REGION" --topic-arn "$SNS_TOPIC_ARN" --subject "$SUBJ" --message "$MSG"'
    }
}

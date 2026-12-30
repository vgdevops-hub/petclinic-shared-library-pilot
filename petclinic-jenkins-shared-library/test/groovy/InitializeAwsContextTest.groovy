import com.lesfurets.jenkins.unit.BasePipelineTest
import org.junit.Before
import org.junit.Test

import static org.junit.Assert.assertEquals
import static org.junit.Assert.assertTrue

class InitializeAwsContextTest extends BasePipelineTest {
    def script
    def observedCommands = []

    @Override
    @Before
    void setUp() throws Exception {
        super.setUp()
        binding.setVariable('env', [AWS_REGION: 'ap-south-1', SERVICE: 'visits-service'])
        helper.registerAllowedMethod('sh', [Map], { Map args ->
            observedCommands << args.script
            return '123456789012\n'
        })
        script = loadScript('vars/initializeAwsContext.groovy')
    }

    @Test
    void resolvesAccountFromInstanceProfileAndBuildsResourceNames() {
        script.call()

        assertEquals('123456789012', binding.getVariable('env').AWS_ACCOUNT)
        assertEquals('123456789012.dkr.ecr.ap-south-1.amazonaws.com', binding.getVariable('env').ECR_REGISTRY)
        assertEquals('petclinic/visits-service', binding.getVariable('env').ECR_REPO)
        assertEquals('arn:aws:sns:ap-south-1:123456789012:petclinic-ci-notifications', binding.getVariable('env').SNS_TOPIC_ARN)
        assertTrue(observedCommands[0].contains('aws sts get-caller-identity'))
    }
}

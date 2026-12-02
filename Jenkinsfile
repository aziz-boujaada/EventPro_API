pipeline {
    agent any

    options {
        skipDefaultCheckout(true)
    }

    stages {

        stage('Checkout') {
            steps {
                git branch: 'main',
                        credentialsId: 'EventPro-GitHub',
                        url: 'https://github.com/aziz-boujaada/EventPro_API.git'
            }
        }

        stage('Build') {
            steps {
                sh 'chmod +x mvnw'
                sh './mvnw clean compile'
            }
        }

        stage('Tests & Code Coverage') {
            steps {
                sh './mvnw verify'
            }

            post {
                always {
                    junit(
                            testResults: 'target/surefire-reports/*.xml',
                            allowEmptyResults: true
                    )

                    recordCoverage(
                            tools: [[
                                            parser: 'JACOCO',
                                            pattern: 'target/site/jacoco/jacoco.xml'
                                    ]]
                    )

                    archiveArtifacts(
                            artifacts: 'target/site/jacoco/**',
                            allowEmptyArchive: true
                    )
                }
            }
        }
    }

    post {
        success {
            echo 'EventPro pipeline completed successfully!'
        }

        failure {
            echo 'EventPro pipeline failed!'
        }

        always {
            echo 'EventPro CI/CD pipeline finished.'
        }
    }
}
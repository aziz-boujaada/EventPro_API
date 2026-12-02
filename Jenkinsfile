pipeline {
    agent any

    options {
        skipDefaultCheckout(true)

        buildDiscarder(logRotator(
                numToKeepStr: '20',
                artifactNumToKeepStr: '10'
        ))

        timestamps()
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
                }
            }
        }

        stage('SonarQube Analysis') {
            steps {
                withSonarQubeEnv('SonarQube') {
                    sh '''
                        ./mvnw org.sonarsource.scanner.maven:sonar-maven-plugin:5.9.0.7382:sonar \
                        -Dsonar.projectKey=EventPro-api \
                        -Dsonar.projectName=EventPro \
                        -Dsonar.coverage.jacoco.xmlReportPaths=target/site/jacoco/jacoco.xml \
                        -Dsonar.coverage.exclusions="**/mapper/**,**/dto/**,**/Controller/**,**/AdviceController/**,**/Enums/**,**/Exception/**,**/Utils/**,**/EventProApplication.java" \
                        -Dsonar.qualitygate.wait=true \
                        -Dsonar.qualitygate.timeout=300
                    '''
                }
            }
        }

        stage('Archive Artifacts') {
            steps {
                sh '''
                    echo "Project: EventPro" > build-info.txt
                    echo "Build: $BUILD_NUMBER" >> build-info.txt
                    echo "Date: $(date -u)" >> build-info.txt
                    echo "Branch: $(git rev-parse --abbrev-ref HEAD)" >> build-info.txt
                    echo "Commit: $(git rev-parse HEAD)" >> build-info.txt
                    echo "Quality Gate: PASSED" >> build-info.txt

                    git log -1 >> build-info.txt
                '''

                archiveArtifacts(
                        artifacts: 'target/*.war, build-info.txt',
                        fingerprint: true
                )
            }
        }
    }

    post {
        always {
            archiveArtifacts(
                    artifacts: 'target/surefire-reports/**, target/site/jacoco/**, target/sonar/report-task.txt',
                    allowEmptyArchive: true
            )

            echo 'EventPro CI/CD pipeline finished.'
        }

        success {
            echo 'EventPro pipeline completed successfully!'
        }

        failure {
            echo 'EventPro pipeline failed!'
        }
    }
}
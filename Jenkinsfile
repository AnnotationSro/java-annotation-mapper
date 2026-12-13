@groovy.transform.Field String MAVEN_VERSION = '3.9.6'
@groovy.transform.Field Map<String, String> JAVA_VERSIONS = [
	'8' : '8.0.462-zulu',
	'11': '11.0.29-zulu',
	'17': '17.0.17-zulu',
	'21': '21.0.9-zulu',
	'25': '25.0.1-zulu',
]
// -P profile enabling deploy, sources and javadoc (maven.deploy.skip=true without it)
@groovy.transform.Field String PUBLISH_PROFILE = 'publish'
// -P profile enabling GPG signing - RELEASE only
@groovy.transform.Field String SIGN_PROFILE = 'sign'
// -P settings.xml profile with altRelease/altSnapshotDeploymentRepository - deploy only, not active by default
@groovy.transform.Field String DEPLOY_REPO_PROFILE = 'jam-deploy'
@groovy.transform.Field String VERSION_VARIANT = '${version-variant}'

// Runs maven with the given JDK (sdkman)
void runMaven(String jdk, String args) {
	sh """#!/bin/bash
		export SDKMAN_DIR="\$HOME/.sdkman"
		[[ -s "\$SDKMAN_DIR/bin/sdkman-init.sh" ]] && source "\$SDKMAN_DIR/bin/sdkman-init.sh"
		sdk install java ${JAVA_VERSIONS[jdk]} && sdk use java ${JAVA_VERSIONS[jdk]}
		sdk install maven ${MAVEN_VERSION} && sdk use maven ${MAVEN_VERSION}

		# After sdkman init - it is not set -e safe
		set -e
		mvn -B ${args}
	"""
}

// null for the scheduled (pollSCM/cron) run
String startedBy() {
	if (currentBuild.getBuildCauses('hudson.triggers.TimerTrigger$TimerTriggerCause') || currentBuild.getBuildCauses('hudson.triggers.SCMTrigger$SCMTriggerCause')) {
		return null
	}
	def userCause = currentBuild.getBuildCauses('hudson.model.Cause$UserIdCause')
	if (userCause) {
		return userCause[0].userName ?: userCause[0].userId
	}
	// No spread operator - not supported by CPS
	def causes = []
	for (def cause : currentBuild.getBuildCauses()) {
		causes.add(cause.shortDescription)
	}
	return causes ? causes.join(', ') : 'unknown'
}

// "<jam.version>0.9.22${version-variant}-SNAPSHOT</jam.version>" -> "0.9.22-SNAPSHOT"
@NonCPS
String jamVersionOf(String pom) {
	def start = pom.indexOf('<jam.version>')
	def end = pom.indexOf('</jam.version>')
	if (start < 0 || end < start) {
		return null
	}
	def raw = pom.substring(start + '<jam.version>'.length(), end).trim()
	// Without the variant the jdk8 and jdk11 artifacts would get the same version
	return raw.contains(VERSION_VARIANT) ? raw.replace(VERSION_VARIANT, '') : null
}

// "0.9.23-SNAPSHOT" -> "<jam.version>0.9.23${version-variant}-SNAPSHOT</jam.version>"
@NonCPS
String withJamVersion(String pom, String version) {
	def start = pom.indexOf('<jam.version>') + '<jam.version>'.length()
	def end = pom.indexOf('</jam.version>')
	def snapshot = version.endsWith('-SNAPSHOT')
	def base = snapshot ? version.substring(0, version.length() - '-SNAPSHOT'.length()) : version
	return pom.substring(0, start) + base + VERSION_VARIANT + (snapshot ? '-SNAPSHOT' : '') + pom.substring(end)
}

// "0.9.22" -> "0.9.23"; null when the last part is not a number
@NonCPS
String nextVersionOf(String version) {
	def idx = version.lastIndexOf('.')
	def last = version.substring(idx + 1)
	return last ==~ /\d+/ ? version.substring(0, idx + 1) + (Long.parseLong(last) + 1) : null
}

String readJamVersion() {
	def version = jamVersionOf(readFile(file: 'pom.xml', encoding: 'UTF-8'))
	if (!version) {
		error("pom.xml: <jam.version> with ${VERSION_VARIANT} not found")
	}
	return version
}

void writeJamVersion(String version) {
	writeFile(file: 'pom.xml', encoding: 'UTF-8', text: withJamVersion(readFile(file: 'pom.xml', encoding: 'UTF-8'), version))
	if (readJamVersion() != version) {
		error("pom.xml: <jam.version> was not changed to ${version}")
	}
}

// Extra -P profiles of the deploy stages; signing only for RELEASE
String deployProfiles() {
	if (params.RELEASE) {
		return "${PUBLISH_PROFILE},${SIGN_PROFILE},${DEPLOY_REPO_PROFILE}"
	}
	return params.PUBLISH ? "${PUBLISH_PROFILE},${DEPLOY_REPO_PROFILE}" : ''
}

// "user | branch | profile"; release state is shown by the badge
void describe(String branch) {
	def profiles = deployProfiles()
	def profile = profiles ? "-P${profiles}" : 'no profile'
	currentBuild.description = "${startedBy() ?: 'automatic'} | ${branch ?: 'checkout'} | ${profile}"
}

// Single release badge shown from the start, replaced on every release step; colour = state (default blue = released)
void releaseBadge(String icon, String text, String style, String link) {
	if (env.RELEASE_BADGE_ID) {
		removeBadges(id: env.RELEASE_BADGE_ID)
	}
	def badge = [icon: "${icon} plugin-ionicons-api", text: text]
	if (style) {
		badge.style = style
	}
	if (link) {
		badge.link = link
	}
	env.RELEASE_BADGE_ID = addBadge(badge).getId()
}

// All variants already in Nexus (not only the last one) - shown when a later step fails
void deployed(String variant) {
	env.DEPLOYED = env.DEPLOYED ? "${env.DEPLOYED}, ${variant}" : variant
}

void releaseStep(String step) {
	if (params.RELEASE) {
		env.RELEASE_STEP = step
		releaseBadge('symbol-bag-check', "Release${env.JAM_RELEASE_VERSION ? " ${env.JAM_RELEASE_VERSION}" : ''}: ${step}", 'color: var(--warning-color)', null)
	}
}

pipeline {
	agent any
	parameters {
		booleanParam(name: 'RELEASE', defaultValue: false, description: 'Release: set the release version in pom.xml (current version without -SNAPSHOT), deploy jdk-8 and jdk-11 with -Ppublish,sign,jam-deploy (GPG signed), then set the next -SNAPSHOT version (last number + 1) and push both commits with the release-<version> tag. Nothing is pushed when a deploy fails.')
		booleanParam(name: 'PUBLISH', defaultValue: false, description: 'SNAPSHOT build: activate -Ppublish,jam-deploy in the deploy stages (sources, javadoc, deploy to Nexus, no GPG signing). Always on for RELEASE.')
	}
	options {
		// Workspace is wiped first, so checkout is done explicitly
		skipDefaultCheckout()
		disableConcurrentBuilds()
		ansiColor('xterm')
		buildDiscarder(logRotator(numToKeepStr: '50', artifactNumToKeepStr: '5'))
		// A release must not be killed between the jdk-8 and jdk-11 deploy
		timeout(time: 15, unit: 'MINUTES')
		timestamps()
	}
	environment {
		// Same as scm developerConnection in pom.xml
		GIT_PUSH_URL = 'git@github.com:AnnotationSro/java-annotation-mapper.git'
		// RELEASE_BROWSE_URL (badge link prefix, version is appended) is an optional Jenkins global env var
	}

	stages {
		stage('Checkout') {
			steps {
				// Shown before anything else; branch of a non-multibranch job is known after checkout
				script {
					describe(env.BRANCH_NAME)
				}
				releaseStep('requested - checkout')
				cleanWs()
				script {
					def scmVars = checkout scm
					env.GIT_BRANCH_NAME = env.BRANCH_NAME ?: (scmVars.GIT_BRANCH ?: 'master').replaceFirst('^origin/', '')
					def profiles = deployProfiles()
					env.DEPLOY_PROFILES = profiles ? ",${profiles}" : ''
					describe(env.GIT_BRANCH_NAME)
					def pomVersion = readJamVersion()
					if (params.RELEASE) {
						if (!pomVersion.endsWith('-SNAPSHOT')) {
							error("RELEASE needs a -SNAPSHOT version in pom.xml, found ${pomVersion}")
						}
						env.JAM_RELEASE_VERSION = pomVersion.replace('-SNAPSHOT', '')
						env.JAM_NEXT_VERSION = nextVersionOf(env.JAM_RELEASE_VERSION) ?: ''
						if (!env.JAM_NEXT_VERSION) {
							error("Cannot compute the next version from ${env.JAM_RELEASE_VERSION} - the last part must be a number")
						}
						env.RELEASE_TAG = "release-${env.JAM_RELEASE_VERSION}"
					}
					releaseStep('requested - running tests')
				}
			}
		}
		stage('Tests jdk-8') {
			steps {
				runMaven('8', 'clean test -Pjdk8,-jdk11,run-jam-tests')
			}
			post {
				always {
					junit testResults: '**/target/surefire-reports/**/*.xml', allowEmptyResults: true
				}
			}
		}
		stage('Tests jdk-11') {
			steps {
				runMaven('11', 'clean test -P-jdk8,jdk11,run-jam-tests')
			}
			post {
				always {
					junit testResults: '**/target/surefire-reports/**/*.xml', allowEmptyResults: true
				}
			}
		}
		stage('Tests jdk-17') {
			steps {
				runMaven('17', 'clean test -P-jdk8,jdk11,run-jam-tests')
			}
			post {
				always {
					junit testResults: '**/target/surefire-reports/**/*.xml', allowEmptyResults: true
				}
			}
		}
		stage('Tests jdk-21') {
			steps {
				runMaven('21', 'clean test -P-jdk8,jdk11,run-jam-tests')
			}
			post {
				always {
					junit testResults: '**/target/surefire-reports/**/*.xml', allowEmptyResults: true
				}
			}
		}
		stage('Tests jdk-25') {
			steps {
				runMaven('25', 'clean test -P-jdk8,jdk11,run-jam-tests')
			}
			post {
				always {
					junit testResults: '**/target/surefire-reports/**/*.xml', allowEmptyResults: true
				}
			}
		}
		// Local commit + tag only; pushed after both deploys succeed
		stage('Prepare release') {
			when { expression { params.RELEASE } }
			steps {
				releaseStep('preparing (version, tag)')
				// Fails before any deploy when the push would fail later (no access, branch moved, tag exists)
				sh '''#!/bin/bash
					set -e
					git checkout -B "$GIT_BRANCH_NAME"
					remote=$(git ls-remote "$GIT_PUSH_URL" "refs/heads/$GIT_BRANCH_NAME" | cut -f1)
					if [ "$remote" != "$(git rev-parse HEAD)" ]; then
						echo "Branch $GIT_BRANCH_NAME was changed in $GIT_PUSH_URL (remote: ${remote:-missing}, build: $(git rev-parse HEAD)) - run the release again"
						exit 1
					fi
					if git ls-remote --exit-code --tags "$GIT_PUSH_URL" "refs/tags/$RELEASE_TAG" >/dev/null; then
						echo "Tag $RELEASE_TAG already exists in $GIT_PUSH_URL"
						exit 1
					fi
					git config user.name >/dev/null || git config user.name 'Jenkins'
					git config user.email >/dev/null || git config user.email 'jenkins@localhost'
				'''
				writeJamVersion(env.JAM_RELEASE_VERSION)
				sh '''
					git commit -m "release $JAM_RELEASE_VERSION" pom.xml
					git tag "$RELEASE_TAG"
				'''
			}
		}
		stage('Deploy jdk-8') {
			steps {
				releaseStep('deploying jdk-8')
				runMaven('8', "clean deploy -Pjdk8,-jdk11${env.DEPLOY_PROFILES} -e")
				script {
					deployed('jdk-8')
				}
			}
		}
		stage('Deploy jdk-11') {
			steps {
				releaseStep('deploying jdk-11')
				runMaven('11', "clean deploy -P-jdk8,jdk11${env.DEPLOY_PROFILES} -e")
				script {
					deployed('jdk-11')
				}
			}
		}
		stage('Finish release') {
			when { expression { params.RELEASE } }
			steps {
				releaseStep("pushing ${env.RELEASE_TAG} and ${env.JAM_NEXT_VERSION}-SNAPSHOT")
				writeJamVersion("${env.JAM_NEXT_VERSION}-SNAPSHOT")
				// Atomic - either both commits with the tag, or nothing
				sh '''
					git commit -m "next dev $JAM_NEXT_VERSION-SNAPSHOT" pom.xml
					git push --atomic "$GIT_PUSH_URL" "HEAD:refs/heads/$GIT_BRANCH_NAME" "refs/tags/$RELEASE_TAG"
				'''
				releaseBadge('symbol-bag-check', "Released ${env.JAM_RELEASE_VERSION}", null, env.RELEASE_BROWSE_URL ? "${env.RELEASE_BROWSE_URL}${env.JAM_RELEASE_VERSION}" : null)
			}
		}
	}

	post {
		// Failed/aborted release: red badge with the failed step; a partial deploy must be visible
		unsuccessful {
			script {
				if (params.RELEASE && env.RELEASE_BADGE_ID) {
					def deployState = env.DEPLOYED ? " - ${env.DEPLOYED} ALREADY DEPLOYED, nothing pushed" : ' - nothing deployed or pushed'
					releaseBadge('symbol-bag-remove', "Release${env.JAM_RELEASE_VERSION ? " ${env.JAM_RELEASE_VERSION}" : ''} failed: ${env.RELEASE_STEP}${deployState}", 'color: var(--error-color)', null)
				}
			}
		}
		// Failed workspace is kept for debugging; the next build wipes it in Checkout
		success {
			cleanWs()
		}
	}
}

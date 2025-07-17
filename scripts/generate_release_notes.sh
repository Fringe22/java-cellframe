#!/bin/bash

# Exit on any error
set -e

# Check if version tag is provided
if [ -z "$CI_COMMIT_TAG" ]; then
    echo "Error: This script should be run in CI with a tag"
    echo "Usage outside CI: $0 <version-tag>"
    exit 1
fi

VERSION_TAG=${CI_COMMIT_TAG:-$1}
RELEASE_NOTES_FILE="release_notes_${VERSION_TAG}.md"
PREV_TAG=$(git describe --tags --abbrev=0 "${VERSION_TAG}^" 2>/dev/null || echo "")

echo "Generating release notes for version ${VERSION_TAG}"
echo "Previous tag: ${PREV_TAG:-'<none>'}"

# Create release notes header
cat > "${RELEASE_NOTES_FILE}" << EOF
# Release Notes for ${VERSION_TAG}

Generated on $(date '+%Y-%m-%d %H:%M:%S')

## Changes in this Release
EOF

# If we have a previous tag, list commits since then
# Otherwise list all commits up to this tag
if [ -n "$PREV_TAG" ]; then
    echo -e "\nChanges since ${PREV_TAG}:\n" >> "${RELEASE_NOTES_FILE}"
    git log "${PREV_TAG}..${VERSION_TAG}" --no-merges --pretty=format:"* %s (%h)" >> "${RELEASE_NOTES_FILE}"
else
    echo -e "\nAll changes up to ${VERSION_TAG}:\n" >> "${RELEASE_NOTES_FILE}"
    git log "${VERSION_TAG}" --no-merges --pretty=format:"* %s (%h)" >> "${RELEASE_NOTES_FILE}"
fi

# Add some statistics
echo -e "\n\n## Statistics" >> "${RELEASE_NOTES_FILE}"
TOTAL_COMMITS=$(git log "${PREV_TAG:+${PREV_TAG}..}${VERSION_TAG}" --no-merges --oneline | wc -l)
CONTRIBUTORS=$(git log "${PREV_TAG:+${PREV_TAG}..}${VERSION_TAG}" --no-merges --format="%aN" | sort -u | wc -l)
FILES_CHANGED=$(git diff --name-only "${PREV_TAG:+${PREV_TAG}..}${VERSION_TAG}" | wc -l)

cat >> "${RELEASE_NOTES_FILE}" << EOF

* Total commits: ${TOTAL_COMMITS}
* Contributors: ${CONTRIBUTORS}
* Files changed: ${FILES_CHANGED}

## Installation

\`\`\`bash
# Download the JAR
wget https://pub.cellframe.net/java/java-cellframe/master/CellframeSDK-${VERSION_TAG#v}.jar

# Verify version
java -jar CellframeSDK-${VERSION_TAG#v}.jar --version
\`\`\`

## Compatibility

* Java 11+
* GLIBC 2.17+ (Linux)
* Windows/macOS supported via multi-platform JAR
EOF

echo "Release notes generated in ${RELEASE_NOTES_FILE}"
cat "${RELEASE_NOTES_FILE}" 
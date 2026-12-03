#!/bin/sh
# Lite checks for SK051-R01, R02, R03 and R06 on a system.yaml (grep/sed/awk only).
# Not legal advice. Regulation last verified: 2026-12-03.
# Usage: sh classify.sh system.yaml   (exit 0 no findings, 1 findings, 2 usage error)
if [ "$#" -ne 1 ] || [ ! -f "$1" ]; then
  echo "usage: classify.sh system.yaml" >&2
  exit 2
fi
file="$1"
found=0

report() {
  printf '%s:%s: %s %s\n' "$file" "$1" "$2" "$3"
  found=1
}

scan() {
  pat="(^|[^a-z0-9])($3)([^a-z0-9]|\$)"
  hit=$(awk -v pat="$pat" '
    /^[A-Za-z0-9_.-]+:/ {
      key = tolower($0); sub(/:.*/, "", key)
      active = (key == "purpose" || key == "users" || key == "data" || key == "automated_decisions")
    }
    /^[ \t]*#/ { next }
    active && tolower($0) ~ pat { print NR; exit }' "$file")
  if [ -n "$hit" ]; then
    report "$hit" "$1" "$2"
  fi
}

role=$(awk '/^role:[ \t]*[A-Za-z]/ { print NR; exit }' "$file")
if [ -z "$role" ]; then
  report 1 SK051-R01 "role not declared (provider, deployer, importer or distributor)"
fi
scan SK051-R02 "purpose matches an Annex III area; likely high-risk" 'cv|resume|recruit[a-z0-9]*|hiring|candidates?|biometric[a-z0-9]*|credit scoring|creditworthiness|proctor[a-z0-9]*|exam scoring|asylum|visa application|border control|law enforcement|court ruling|elections?|critical infrastructure'
scan SK051-R03 "potentially prohibited practice (Art. 5)" 'social scoring|subliminal|exploiting vulnerabilit[a-z0-9]*|untargeted scraping|predictive policing|emotion recognition in the workplace'
notice=$(awk 'tolower($0) ~ /^transparency_notice:[ \t]*(yes|true)/ { print NR; exit }' "$file")
if [ -z "$notice" ]; then
  scan SK051-R06 "transparency duty without a declared notice" 'chatbots?|conversational|virtual assistant|deepfakes?|synthetic content|generated content'
fi
exit "$found"

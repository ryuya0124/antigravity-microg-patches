#!/usr/bin/env bash
# Read-only inventory. A merge or new tag is a reason to retest, not a login result.
set -euo pipefail
export GH_PROMPT_DISABLED=1
snapshot() {
    for number in 4052 4119 4128; do
        gh api "repos/microg/GmsCore/pulls/$number" |
            jq -ce '{kind:"pr",url:.html_url,number,title,state,merged,head:.head.sha}'
    done
    for repo in microg/GmsCore MorpheApp/MicroG-RE; do
        gh api "repos/$repo/releases?per_page=30" |
            jq -ce --arg repo "$repo" '
                map(select(.draft == false)) | sort_by(.published_at) | reverse |
                if length == 0 then error("missing release for " + $repo) else
                    {kind:"release",repo:$repo,latest:.[0].tag_name,url:.[0].html_url,
                     stable:(map(select(.prerelease == false))[0].tag_name)}
                end'
    done
}
snapshot | jq -es '
    if length != 5 then error("incomplete upstream inventory") else
        {pullRequests:map(select(.kind=="pr") | del(.kind)),
         releases:map(select(.kind=="release") | del(.kind))}
    end'

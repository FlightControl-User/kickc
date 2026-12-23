#!/usr/bin/env bash
# Update KickC Test Reference files
# Usage: update-ref <folder-output>
export REF_HOME="$(dirname $(readlink -f $0))/../ref"
export UPD_HOME=$(readlink -f $1)
echo "References: ${REF_HOME}"
echo "Updates: ${UPD_HOME}"
rm -f ${UPD_HOME}/update.sh
pushd "${UPD_HOME}"

for i in $(find . -type f | grep -v '/bin/'); do
    # Clean the file path by removing the leading './'
    clean_path=${i#./}
    dir=$(dirname "${clean_path}")
    full_dir=${REF_HOME}/${dir}

    # Create the directory and check for errors
    echo "Creating directory: ${full_dir}"
    mkdir -p "${full_dir}"
    if [ $? -ne 0 ]; then
        echo "Failed to create directory: ${full_dir}"
        exit 1
    fi

    # Copy the file and check for errors
    echo "Copying file: ${UPD_HOME}/${clean_path} to ${full_dir}/$(basename ${clean_path})"
    cp "${UPD_HOME}/${clean_path}" "${full_dir}/$(basename ${clean_path})"
    if [ $? -ne 0 ]; then
        echo "Failed to copy file: ${UPD_HOME}/${clean_path} to ${full_dir}/$(basename ${clean_path})"
        exit 1
    fi
done

popd



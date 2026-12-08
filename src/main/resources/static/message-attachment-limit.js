const maxMessageAttachmentBytes = 1024 * 1024;

document.addEventListener("change", (event) => {
    const input = event.target;
    if (!(input instanceof HTMLInputElement) || !input.matches('#root input[type="file"][multiple]')) {
        return;
    }

    const selectedFiles = Array.from(input.files);
    const acceptedFiles = selectedFiles.filter((file) => file.size <= maxMessageAttachmentBytes);
    if (selectedFiles.length === acceptedFiles.length) {
        return;
    }

    // Replace the selection before the chat component receives the change event.
    const transfer = new DataTransfer();
    for (const file of acceptedFiles) {
        transfer.items.add(file);
    }
    input.files = transfer.files;
    window.alert("첨부 파일은 파일당 1MB 이하만 선택할 수 있습니다.");
}, true);

// API endpoint for the Vowel/Consonant Counting application
const BASE_URL = 'http://localhost:8089/checkchar';

// Get DOM elements
const stringInput = document.getElementById('stringInput');
const fileInput = document.getElementById('fileInput');
const submitButton = document.getElementById('submitButton');
// Removed uploadButton as its logic is merged into submitButton
const cancelButton = document.getElementById('cancelButton');
const clearButton = document.getElementById('clearButton');
const editButtons = document.getElementById('editButtons'); // Container for Cancel button
const stringList = document.getElementById('vc-results-body'); // Updated to match HTML tbody ID
const loadingMessage = document.getElementById('loadingMessage');
const messageBox = document.getElementById('messageBox'); // Updated to match HTML message box
const messageContent = document.getElementById('messageContent');

let editingItemId = null; // To store the ID of the item being edited

// --- Event Listeners ---

// Initial load of VC results
document.addEventListener('DOMContentLoaded', () => {
	// Make editItem and handleDeleteConfirmation globally accessible for onclick attributes
	window.editItem = editItem;
	window.handleDeleteConfirmation = handleDeleteConfirmation;
	fetchcheckCharResults();
});

// Handle form submission (add, update, or file upload)
if (submitButton) submitButton.addEventListener('click', handleFormSubmit);

// Handle Cancel Edit button click
if (cancelButton) cancelButton.addEventListener('click', () => {
	resetForm();
});

// Handle Clear Input button click
if (clearButton) clearButton.addEventListener('click', () => {
	if (stringInput) stringInput.value = '';
	if (fileInput) fileInput.value = ''; // Clear file input as well
});

// --- API Calls ---

/**
 * Fetches and displays all vc results from the backend.
 */
async function fetchcheckCharResults() {
	// 1. Show loading state immediately
	if (loadingMessage) loadingMessage.classList.remove('hidden');
	if (stringList) stringList.innerHTML = '';

	hideMessage();

	try {
		const response = await fetch(`${BASE_URL}/get`);
		if (!response.ok) {
			throw new Error(`HTTP error! status: ${response.status}`);
		}
		const results = await response.json();
		renderCharResults(results);
	} catch (error) {
		// If the fetch fails, show an error message
		showMessage('Failed to fetch character check results. Please check the server connection.', 'error');
		console.error('Error fetching data:', error);
	} finally {
		// 2. Hide loading state regardless of success or failure
		if (loadingMessage) loadingMessage.classList.add('hidden');
	}
}

/**
 * Adds a new string to the backend for counting.
 * @param {string} inputValue The string to process.
 */
async function addCharResult(inputValue) {

	const charValue = inputValue.slice(0, 1);

	try {
		const response = await fetch(`${BASE_URL}/save`, {
			method: 'POST',
			headers: {
				'Content-Type': 'application/json',
			},
			body: JSON.stringify({ input: charValue }),
		});
		if (!response.ok) {
			const errorText = await response.text();
			throw new Error(errorText || `HTTP error! status: ${response.status}`);
		}
		await fetchcheckCharResults();
		showMessage('String processed and added successfully!', 'success');
		resetForm();
	} catch (error) {
		showMessage(`Failed to add string: ${error.message}`, 'error');
		console.error('Error adding data:', error);
	}
}

/**
 * Updates an existing string result in the backend.
 * @param {number} id The ID of the item to update.
 * @param {string} inputValue The new string.
 */
async function updateCharResult(id, inputValue) {

	const charValue = inputValue.slice(0, 1);

	try {
		const response = await fetch(`${BASE_URL}/update`, {
			method: 'PUT',
			headers: {
				'Content-Type': 'application/json',
			},
			body: JSON.stringify({ id: id, input: charValue }),
		});
		if (!response.ok) {
			const errorText = await response.text();
			throw new Error(errorText || `HTTP error! status: ${response.status}`);
		}
		await fetchcheckCharResults();
		showMessage('String result updated successfully!', 'success');
		resetForm();
	} catch (error) {
		showMessage(`Failed to update string: ${error.message}`, 'error');
		console.error('Error updating data:', error);
	}
}

/**
 * Deletes a factorial result from the backend.
 * @param {number} id The ID of the item to delete.
 */
async function deleteCharResult(id) {
	try {
		const response = await fetch(`${BASE_URL}/delete`, {
			method: 'DELETE',
			headers: {
				'Content-Type': 'application/json',
			},
			body: JSON.stringify({ id: id }),
		});
		if (!response.ok) {
			throw new Error(`HTTP error! status: ${response.status}`);
		}
		await fetchcheckCharResults();
		showMessage('Record deleted successfully!', 'success');
	} catch (error) {
		showMessage('Failed to delete record. Please try again.', 'error');
		console.error('Error deleting data:', error);
	}
}


/**
 * Handles the file upload.
 * It targets the /bulkinsert2 controller endpoint.
 */
async function handleFileUpload() {
	const file = fileInput.files[0];
	if (!file) {
		showMessage('File input is empty, this should not happen.', 'error');
		return;
	}

	if (loadingMessage) loadingMessage.classList.remove('hidden');
	hideMessage();

	const formData = new FormData();
	formData.append('file', file); // 'file' must match the @RequestParam("file") in the controller

	try {
		// Uses /bulkinsert as defined in the user's initial JS structure
		const response = await fetch(`${BASE_URL}/bulkinsert`, {
			method: 'POST',
			body: formData,
		});

		if (!response.ok) {
			const errorText = await response.text();
			throw new Error(errorText || `HTTP error! status: ${response.status}`);
		}

		const result = await response.text();
		showMessage(result, 'success'); // Show the success message from the backend
		await fetchcheckCharResults(); // Refresh the list to show new file data
	} catch (error) {
		showMessage(`File upload failed: ${error.message}`, 'error');
		console.error('Error uploading file:', error);
	} finally {
		if (loadingMessage) loadingMessage.classList.add('hidden');
		if (fileInput) fileInput.value = ''; // Clear the file input
		resetForm();
	}
}

// --- UI Logic and Handlers ---

/**
 * Handles the form submission for adding, updating, and file upload.
 */
function handleFormSubmit() {
	// 1. Check if a file is selected for bulk insert
	if (fileInput && fileInput.files.length > 0) {
		handleFileUpload();
		return;
	}

	// 2. If no file is selected, handle single string input (save/update)
	const inputValue = stringInput.value.trim();
	if (!inputValue) {
		showMessage('Please enter a string or select a file to upload.', 'error');
		return;
	}

	if (editingItemId) {
		updateCharResult(editingItemId, inputValue);
	} else {
		addCharResult(inputValue);
	}
}

/**
 * Renders the list of string results on the page using table rows.
 * @param {Array<Object>} results The array of string result objects.
 */
function renderCharResults(results) {
	if (!stringList) return; // Null Guard

	stringList.innerHTML = '';
	if (results.length === 0) {
		stringList.innerHTML = '<tr><td colspan="5" class="text-center py-4 text-gray-500 italic">No strings saved yet. Add one above!</td></tr>';
		return;
	}
	// Sort by ID descending so the newest items are at the top
	results.sort((a, b) => b.id - a.id);

	results.forEach(item => {
		const statusColor = item.status === 'PROCESSED' ? 'text-green-600' : 'text-yellow-600';

		const row = document.createElement('tr');
		row.className = 'bg-white hover:bg-gray-50';

		row.innerHTML = `
			<td class="px-2 py-3 text-sm text-gray-500 font-mono">${item.id}</td>
			<td class="px-2 py-3 text-sm font-medium text-gray-900 break-words max-w-xs">${item.input}</td>
			<td class="px-2 py-3 text-sm text-gray-700 font-semibold"> ${item.result || 'Processing...'}</td>
			<td class="px-2 py-3 text-xs text-gray-500 truncate font-mono" title="${item.s3Path}">
			                ${item.s3Path} </td>			
			<td class="px-2 py-3 text-center text-sm space-x-2">
				<button onclick="window.editItem(${item.id}, \`${item.input}\`)" class="text-yellow-600 hover:text-yellow-800 font-semibold transition-colors">Edit</button>
				<button onclick="window.handleDeleteConfirmation(${item.id})" class="text-red-600 hover:text-red-800 font-semibold transition-colors">Delete</button>
			</td>
		`;

		stringList.appendChild(row);
	});
}

/**
 * Sets the form to "edit" mode.
 * @param {number} id The ID of the item to edit.
 * @param {string} input The input value of the item to edit.
 */
function editItem(id, inputValue) {
	if (stringInput && editButtons && submitButton) {
		stringInput.value = inputValue;
		editingItemId = id;
		submitButton.textContent = 'Update';
		// Show the cancel/edit buttons container
		editButtons.classList.remove('hidden');
		stringInput.focus();
	}
	hideMessage();
}

/**
 * Provides a custom confirmation for deletion (since alert/confirm are disallowed).
 * @param {number} id The ID of the item to delete.
 */
function handleDeleteConfirmation(id) {
	// Using window.confirm as a temporary measure in this constrained environment
	const isConfirmed = window.confirm('Are you sure you want to delete this record?');
	if (isConfirmed) {
		deleteCharResult(id);
	}
}


/**
 * Resets the form to its initial state.
 */
function resetForm() {
	if (stringInput) stringInput.value = '';
	if (submitButton) submitButton.textContent = 'Submit';
	editingItemId = null;
	// Hide the cancel/edit buttons container
	if (editButtons) editButtons.classList.add('hidden');
	if (fileInput) fileInput.value = '';
	hideMessage();
}

/**
 * Displays a custom message box (error or success).
 * @param {string} message The message to display.
 * @param {string} type The type of message ('error' or 'success').
 */
function showMessage(message, type) {
	// NULL GUARD: Ensure elements exist before trying to modify their classList
	if (!messageBox || !messageContent) return;

	// Reset classes
	messageBox.className = 'px-4 py-3 rounded-md mb-4 border';
	messageBox.classList.remove('hidden');
	messageContent.textContent = message;

	if (type === 'error') {
		messageBox.classList.add('bg-red-100', 'border-red-400', 'text-red-700');
	} else if (type === 'success') {
		messageBox.classList.add('bg-green-100', 'border-green-400', 'text-green-700');
	}
}

/**
 * Hides the message box.
 */
function hideMessage() {
	// NULL GUARD: Ensure elements exist before trying to modify their classList
	if (!messageBox || !messageContent) return;

	messageBox.classList.add('hidden');
	messageContent.textContent = '';
}

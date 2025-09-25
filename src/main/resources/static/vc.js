// API endpoint for the factorial application
const BASE_URL = 'http://localhost:8089/countVC';

// Get DOM elements
const stringInput = document.getElementById('stringInput');
const fileInput = document.getElementById('fileInput');
const submitButton = document.getElementById('submitButton');
const uploadButton = document.getElementById('uploadButton');
const cancelButton = document.getElementById('cancelButton');
const clearButton = document.getElementById('clearButton');
const editButtons = document.getElementById('editButtons');
const stringList = document.getElementById('stringList');
const loadingMessage = document.getElementById('loadingMessage');
const messageBox = document.getElementById('messageBox');
const messageContent = document.getElementById('messageContent');

let editingItemId = null; // To store the ID of the item being edited

// --- Event Listeners ---

// Initial load of VC results
document.addEventListener('DOMContentLoaded', fetchVCResults);

// Handle form submission (add or update)
submitButton.addEventListener('click', handleFormSubmit);

// Handle file upload
uploadButton.addEventListener('click', handleFileUpload);

// Handle Cancel Edit button click
cancelButton.addEventListener('click', () => {
	resetForm();
});

// Handle Clear Input button click
clearButton.addEventListener('click', () => {
	stringInput.value = '';
});

// --- API Calls ---

/**
 * Fetches and displays all vc results from the backend.
 */
async function fetchVCResults() {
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
		renderVCResults(results);
	} catch (error) {
		// If the fetch fails, show an error message
		showMessage('Failed to fetch VC results. Please check the server connection.', 'error');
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
async function addVCResult(inputValue) {
	try {
		const response = await fetch(`${BASE_URL}/add-string`, {
			method: 'POST',
			headers: {
				'Content-Type': 'application/json',
			},
			body: JSON.stringify({ originalString: inputValue }), // Send the string
		});
		if (!response.ok) {
			const errorText = await response.text();
			throw new Error(errorText || `HTTP error! status: ${response.status}`);
		}
		await fetchVCResults(); // Refresh the list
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
async function updateVCResult(id, inputValue) {
	try {
		const response = await fetch(`${BASE_URL}/update`, {
			method: 'PUT',
			headers: {
				'Content-Type': 'application/json',
			},
			body: JSON.stringify({ id: id, originalString: inputValue }),
		});
		if (!response.ok) {
			const errorText = await response.text();
			throw new Error(errorText || `HTTP error! status: ${response.status}`);
		}
		await fetchVCResults(); // Refresh the list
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
async function deleteVCResult(id) {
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
		await fetchVCResults(); // Refresh the list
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
		showMessage('Please select a file to upload.', 'error');
		return;
	}

	if (loadingMessage) loadingMessage.classList.remove('hidden');
	hideMessage();

	const formData = new FormData();
	formData.append('file', file);

	try {
		const response = await fetch(`${BASE_URL}/bulkinsert2`, {
			method: 'POST',
			body: formData,
		});

		if (!response.ok) {
			const errorText = await response.text();
			throw new Error(errorText || `HTTP error! status: ${response.status}`);
		}

		const result = await response.text();
		showMessage(result, 'success'); // Show the success message from the backend
		await fetchVCResults(); // Refresh the list to show new file data
	} catch (error) {
		showMessage(`File upload failed: ${error.message}`, 'error');
		console.error('Error uploading file:', error);
	} finally {
		if (loadingMessage) loadingMessage.classList.add('hidden');
		if (fileInput) fileInput.value = ''; // Clear the file input
		resetForm();
	}
}

// Call this function on page load
document.addEventListener('DOMContentLoaded', () => {
    // The fetchVCResults call is already handled by the DOMContentLoaded listener above
});

// --- UI Logic and Handlers ---

/**
 * Handles the form submission for both adding and updating.
 */
function handleFormSubmit() {
	const inputValue = stringInput.value.trim();
	if (!inputValue) {
		showMessage('Please enter a string.', 'error');
		return;
	}
	
	if (editingItemId) {
		updateVCResult(editingItemId, inputValue);
	} else {
		addVCResult(inputValue);
	}
}

/**
 * Renders the list of string results on the page.
 * @param {Array<Object>} results The array of string result objects.
 */
function renderVCResults(results) {
	if (!stringList) return; // Null Guard
	
	stringList.innerHTML = '';
	if (results.length === 0) {
		stringList.innerHTML = '<p class="text-center text-gray-500 italic">No strings saved yet. Add one above!</p>';
		return;
	}
	// Sort by ID descending so the newest items are at the top
	results.sort((a, b) => b.id - a.id); 

	results.forEach(item => {
		const itemDiv = document.createElement('div');
		itemDiv.className = 'p-4 bg-white rounded-xl shadow-sm flex flex-col md:flex-row justify-between items-center space-y-2 md:space-y-0';
		
		// Determine color based on status
		const statusColor = item.status === 'PROCESSED' ? 'text-green-600' : 'text-yellow-600';

		itemDiv.innerHTML = `
            <div class="flex-1 space-y-1">
                <p class="text-xs text-gray-400">ID: ${item.id} | Status: <span class="${statusColor} font-semibold">${item.status}</span></p>
                <p class="text-lg font-medium text-gray-900 break-words">Input: <span class="text-blue-600">${item.originalString}</span></p>
                <div class="flex space-x-4 text-sm">
					<p class="text-gray-500">Vowels: <span class="font-mono text-gray-800 font-semibold">${item.vowels}</span></p>
					<p class="text-gray-500">Consonants: <span class="font-mono text-gray-800 font-semibold">${item.consonants}</span></p>
				</div>
				${item.fileName ? `<p class="text-xs text-gray-500">Source File: ${item.fileName}</p>` : ''}
				<p class="text-xs text-gray-400 truncate">S3 Path: ${item.s3PathString}</p>
            </div>
            <div class="flex space-x-2">
                <button onclick="editItem(${item.id}, \`${item.originalString}\`)" class="px-4 py-2 text-sm bg-yellow-500 text-white font-semibold rounded-lg hover:bg-yellow-600 transition-colors shadow-md">Edit</button>
                <button onclick="handleDeleteConfirmation(${item.id})" class="px-4 py-2 text-sm bg-red-500 text-white font-semibold rounded-lg hover:bg-red-600 transition-colors shadow-md">Delete</button>
            </div>
        `;

		stringList.appendChild(itemDiv);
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
        deleteVCResult(id);
    }
}


/**
 * Resets the form to its initial state.
 */
function resetForm() {
	if (stringInput) stringInput.value = '';
	if (submitButton) submitButton.textContent = 'Submit';
	editingItemId = null;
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
	messageBox.classList.remove('hidden', 'bg-red-100', 'border-red-400', 'text-red-700', 'bg-green-100', 'border-green-400', 'text-green-700');
	messageContent.textContent = message;
	
	// Add border for visibility
	messageBox.classList.add('border');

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

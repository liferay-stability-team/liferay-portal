/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {render, screen} from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import React from 'react';

import FileEntryPicker from '../../../src/main/resources/META-INF/resources/js/document_library/FileEntryPicker';

const NAMESPACE = '_namespace_';

async function selectAndRemoveFile({clearFileNameOnRemove, fileName}) {
	render(
		<>
			<input aria-label="file-name" id={`${NAMESPACE}fileName`} />

			<FileEntryPicker
				clearFileNameOnRemove={clearFileNameOnRemove}
				maxFileSize={1000}
				maxMimeTypeSize={{}}
				namespace={NAMESPACE}
				validExtensions=".pdf"
			/>
		</>
	);

	window[`${NAMESPACE}updateFileNameAndTitle`] = () => {
		document.getElementById(`${NAMESPACE}fileName`).value =
			fileName ?? 'upload.pdf';
	};

	await userEvent.upload(
		document.getElementById(`${NAMESPACE}file`),
		new File(['content'], 'upload.pdf', {type: 'application/pdf'})
	);

	expect(screen.getByText('upload.pdf')).toBeInTheDocument();

	await userEvent.click(screen.getByRole('button', {name: ''}));

	expect(screen.queryByText('upload.pdf')).not.toBeInTheDocument();

	return screen.getByLabelText('file-name');
}

describe('FileEntryPicker', () => {
	afterEach(() => {
		delete window[`${NAMESPACE}updateFileNameAndTitle`];
	});

	it('clears the file name filled in from the removed file', async () => {
		const fileNameInput = await selectAndRemoveFile({
			clearFileNameOnRemove: true,
		});

		expect(fileNameInput).toHaveValue('');
	});

	it('keeps a file name that differs from the removed file', async () => {
		const fileNameInput = await selectAndRemoveFile({
			clearFileNameOnRemove: true,
			fileName: 'formulir.pdf',
		});

		expect(fileNameInput).toHaveValue('formulir.pdf');
	});

	it('keeps the file name when clearing on remove is disabled', async () => {
		const fileNameInput = await selectAndRemoveFile({
			clearFileNameOnRemove: false,
		});

		expect(fileNameInput).toHaveValue('upload.pdf');
	});
});

/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import Blogs from '../../src/main/resources/META-INF/resources/js/blogs/blogs';

describe('Blogs', () => {
	let blogs;

	beforeEach(() => {
		blogs = Object.create(Blogs.prototype);
	});

	describe('_getContentImages', () => {
		it('does not run an image event handler carried by the content', () => {
			const onError = jest.fn();

			window.__onImageError = onError;

			const images = blogs._getContentImages(
				'<p>hello</p><img onerror="window.__onImageError()" ' +
					'src="/missing.png">'
			);

			expect(images).toHaveLength(1);
			expect(onError).not.toHaveBeenCalled();
			expect(images[0].ownerDocument.defaultView).toBeNull();

			delete window.__onImageError;
		});

		it('returns the wrapping picture element for a nested image', () => {
			const images = blogs._getContentImages(
				'<picture><img src="/photo.png" /></picture>'
			);

			expect(images).toHaveLength(1);
			expect(images[0].tagName).toBe('PICTURE');
		});
	});
});

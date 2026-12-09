/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {Page, expect, mergeTests} from '@playwright/test';

import {apiHelpersTest} from '../../../fixtures/apiHelpersTest';
import {dataApiHelpersTest} from '../../../fixtures/dataApiHelpersTest';
import {isolatedSiteTest} from '../../../fixtures/isolatedSiteTest';
import {loginTest} from '../../../fixtures/loginTest';
import getRandomString from '../../../utils/getRandomString';

const test = mergeTests(
	apiHelpersTest,
	dataApiHelpersTest,
	isolatedSiteTest,
	loginTest()
);

const PUBLIC_RENDER_PARAM_PREFIX = 'p_r_p_';

async function setUpBlogsWidgetPage({apiHelpers, site}) {
	const vocabularyName = getRandomString();
	const categoryName = getRandomString();
	const tagName = getRandomString().toLowerCase();

	const vocabulary =
		await apiHelpers.headlessAdminTaxonomy.postSiteTaxonomyVocabulary({
			name: vocabularyName,
			siteId: String(site.id),
		});

	const category =
		await apiHelpers.headlessAdminTaxonomy.postTaxonomyVocabularyTaxonomyCategory(
			{
				name: categoryName,
				vocabularyId: vocabulary.id,
			}
		);

	await apiHelpers.headlessDelivery.postBlog(site.id, {
		headline: getRandomString(),
		keywords: [tagName],
		taxonomyCategoryIds: [category.id],
		viewableBy: 'Anyone',
	});

	const layout = await apiHelpers.jsonWebServicesLayout.addLayout({
		groupId: site.id,
		options: {type: 'portlet'},
		title: getRandomString(),
		typeSettings:
			'layout-template-id=1_column\n' +
			'column-1=com_liferay_blogs_web_portlet_BlogsPortlet\n',
	});

	return {
		categoryId: category.id,
		categoryName,
		pageUrl: `/web${site.friendlyUrlPath}${layout.friendlyURL}`,
		tagName,
		vocabularyName,
	};
}

async function goToFilterUrl(page: Page, pageUrl: string, params: string) {
	await page.goto(`${pageUrl}?${params}`);
}

test(
	'Does not carry a sticky category filter into a tag-only URL',
	{tag: '@LPD-119889'},
	async ({apiHelpers, page, site}) => {
		const {categoryId, categoryName, pageUrl, tagName, vocabularyName} =
			await setUpBlogsWidgetPage({apiHelpers, site});

		await goToFilterUrl(
			page,
			pageUrl,
			`${PUBLIC_RENDER_PARAM_PREFIX}categoryId=${categoryId}`
		);

		await expect(page.getByText(categoryName)).toBeVisible();

		await goToFilterUrl(
			page,
			pageUrl,
			`${PUBLIC_RENDER_PARAM_PREFIX}tag=${tagName}`
		);

		await expect(page.getByText(tagName)).toBeVisible();
		await expect(page.getByText(vocabularyName)).toBeHidden();
		await expect(page.getByText(categoryName)).toBeHidden();
	}
);

test(
	'Does not carry a sticky tag filter into a category-only URL',
	{tag: '@LPD-119889'},
	async ({apiHelpers, page, site}) => {
		const {categoryId, categoryName, pageUrl, tagName, vocabularyName} =
			await setUpBlogsWidgetPage({apiHelpers, site});

		await goToFilterUrl(
			page,
			pageUrl,
			`${PUBLIC_RENDER_PARAM_PREFIX}tag=${tagName}`
		);

		await expect(page.getByText(tagName)).toBeVisible();

		await goToFilterUrl(
			page,
			pageUrl,
			`${PUBLIC_RENDER_PARAM_PREFIX}categoryId=${categoryId}`
		);

		await expect(page.getByText(categoryName)).toBeVisible();
		await expect(page.getByText(vocabularyName)).toBeVisible();
		await expect(page.getByText(tagName)).toBeHidden();
	}
);

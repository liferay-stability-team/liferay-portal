/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.blogs.web.internal.display.context;

import com.liferay.blogs.model.BlogsEntry;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Saurasish Basak
 */
public class BlogsEditEntryDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetContent() {

		// With a stored entry

		String content = RandomTestUtil.randomString();

		BlogsEntry blogsEntry = Mockito.mock(BlogsEntry.class);

		Mockito.when(
			blogsEntry.getContent()
		).thenReturn(
			content
		);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setParameter(
			"content", RandomTestUtil.randomString());

		BlogsEditEntryDisplayContext blogsEditEntryDisplayContext =
			new BlogsEditEntryDisplayContext(
				null, null, blogsEntry, null, null, mockHttpServletRequest,
				null, null, null);

		Assert.assertEquals(content, blogsEditEntryDisplayContext.getContent());

		// Without a stored entry

		blogsEditEntryDisplayContext = new BlogsEditEntryDisplayContext(
			null, null, null, null, null, new MockHttpServletRequest(), null,
			null, null);

		Assert.assertEquals(
			StringPool.BLANK, blogsEditEntryDisplayContext.getContent());
	}

}
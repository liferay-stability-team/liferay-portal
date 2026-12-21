/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.wiki.internal.engine.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.wiki.engine.WikiEngineRenderer;
import com.liferay.wiki.model.WikiNode;
import com.liferay.wiki.model.WikiPage;
import com.liferay.wiki.test.util.WikiTestUtil;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Tejesh Boggavarapu
 */
@RunWith(Arquillian.class)
public class WikiEngineRendererImplTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_wikiNode = WikiTestUtil.addNode(_group.getGroupId());
	}

	@Test
	@TestInfo("LPD-120865")
	public void testConvert() throws Exception {
		String title = RandomTestUtil.randomString();

		_testConvert(
			title + " &#34; onerror=&#34;alert(1)&#34; &#39; &amp;",
			title + " \" onerror=\"alert(1)\" ' &");
		_testConvert(title, title);
	}

	private void _testConvert(String expectedTitle, String title)
		throws Exception {

		String attachmentURLPrefix = RandomTestUtil.randomString();

		WikiPage wikiPage = WikiTestUtil.addPage(
			TestPropsValues.getUserId(), _wikiNode.getNodeId(), title,
			"{{image.png|[$WIKI_PAGE_NAME$]}}\n\n[$WIKI_PAGE_NAME$]", true,
			ServiceContextTestUtil.getServiceContext(_group.getGroupId()));

		Assert.assertEquals(
			StringBundler.concat(
				"<p><img alt=\"", expectedTitle, "\" src=\"",
				attachmentURLPrefix, "image.png\" /> </p><p>", expectedTitle,
				" </p>"),
			_wikiEngineRenderer.convert(
				wikiPage, null, null, attachmentURLPrefix));
	}

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private WikiEngineRenderer _wikiEngineRenderer;

	private WikiNode _wikiNode;

}
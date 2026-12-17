/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.adaptive.media.web.internal.servlet.test;

import com.liferay.adaptive.media.image.configuration.AMImageConfigurationHelper;
import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.servlet.HttpHeaders;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.FileUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.servlet.Servlet;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * @author Tejesh Boggavarapu
 */
@RunWith(Arquillian.class)
public class AMServletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_amImageConfigurationHelper.addAMImageConfigurationEntry(
			_group.getCompanyId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), _UUID,
			HashMapBuilder.put(
				"max-height", String.valueOf(RandomTestUtil.randomInt())
			).put(
				"max-width", String.valueOf(RandomTestUtil.randomInt())
			).build());
	}

	@After
	public void tearDown() throws Exception {
		_amImageConfigurationHelper.disableAMImageConfigurationEntry(
			_group.getCompanyId(), _UUID);
		_amImageConfigurationHelper.deleteAMImageConfigurationEntry(
			_group.getCompanyId(), _UUID);
	}

	@Test
	@TestInfo("LPD-119977")
	public void testDoGet() throws Exception {
		String html = StringBundler.concat(
			"<html><body>", RandomTestUtil.randomString(), "</body></html>");
		String javaScript = StringBundler.concat(
			"alert('", RandomTestUtil.randomString(), "');");

		_testDoGet(
			FileUtil.getBytes(AMServletTest.class, "dependencies/image.jpg"),
			HttpHeaders.CONTENT_DISPOSITION_INLINE, ".jpg",
			ContentTypes.IMAGE_JPEG);
		_testDoGet(
			html.getBytes(), HttpHeaders.CONTENT_DISPOSITION_ATTACHMENT,
			".html", ContentTypes.TEXT_HTML);
		_testDoGet(
			javaScript.getBytes(), HttpHeaders.CONTENT_DISPOSITION_ATTACHMENT,
			".js", ContentTypes.TEXT_JAVASCRIPT);
	}

	private void _testDoGet(
			byte[] bytes, String expectedContentDispositionType,
			String extension, String mimeType)
		throws Exception {

		FileEntry fileEntry = _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), _group.getGroupId(),
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString() + extension, mimeType, bytes, null,
			null, null,
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest("GET", RandomTestUtil.randomString());

		mockHttpServletRequest.setAttribute(
			WebKeys.USER, TestPropsValues.getUser());
		mockHttpServletRequest.setPathInfo(
			StringBundler.concat(
				"/image/", fileEntry.getFileEntryId(), "/", _UUID, "/",
				fileEntry.getFileName()));

		MockHttpServletResponse mockHttpServletResponse =
			new MockHttpServletResponse();

		_servlet.service(mockHttpServletRequest, mockHttpServletResponse);

		String contentDisposition = mockHttpServletResponse.getHeader(
			HttpHeaders.CONTENT_DISPOSITION);

		Assert.assertTrue(
			contentDisposition.startsWith(expectedContentDispositionType));
	}

	private static final String _UUID = RandomTestUtil.randomString();

	@Inject
	private AMImageConfigurationHelper _amImageConfigurationHelper;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@DeleteAfterTestRun
	private Group _group;

	@Inject(
		filter = "component.name=com.liferay.adaptive.media.web.internal.servlet.AMServlet",
		type = Servlet.class
	)
	private Servlet _servlet;

}
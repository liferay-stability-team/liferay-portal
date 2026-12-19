/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.bookmarks.web.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.bookmarks.constants.BookmarksFolderConstants;
import com.liferay.bookmarks.constants.BookmarksPortletKeys;
import com.liferay.bookmarks.model.BookmarksFolder;
import com.liferay.bookmarks.test.util.BookmarksTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.PortletURLFactory;
import com.liferay.portal.kernel.portlet.url.builder.ResourceURLBuilder;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.servlet.PortletServlet;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.osgi.web.portlet.container.test.util.PortletContainerTestUtil;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletRequest;

import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Luis Ortiz
 */
@RunWith(Arquillian.class)
public class InfoPanelMVCResourceCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group1 = GroupTestUtil.addGroup();
		_group2 = GroupTestUtil.addGroup();

		_layout = LayoutTestUtil.addTypePortletLayout(_group1);

		LayoutTestUtil.addPortletToLayout(
			_layout, BookmarksPortletKeys.BOOKMARKS);
	}

	@Test
	@TestInfo("LPD-121167")
	public void testDoServeResource() throws Exception {
		BookmarksFolder bookmarksFolder1 = BookmarksTestUtil.addFolder(
			_group1.getGroupId(), RandomTestUtil.randomString());

		String body = _serveResource(bookmarksFolder1.getFolderId());

		Assert.assertTrue(body.contains(bookmarksFolder1.getName()));

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(_group2.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		BookmarksFolder bookmarksFolder2 = BookmarksTestUtil.addFolder(
			BookmarksFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), serviceContext);

		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				PortletServlet.class.getName(), LoggerTestUtil.ERROR)) {

			Assert.assertEquals(
				StringPool.BLANK,
				_serveResource(bookmarksFolder2.getFolderId()));

			List<LogEntry> logEntries = logCapture.getLogEntries();

			LogEntry logEntry = logEntries.get(0);

			Throwable throwable = logEntry.getThrowable();

			Assert.assertTrue(
				throwable.getCause() instanceof
					PrincipalException.MustHavePermission);

			Assert.assertEquals(logEntries.toString(), 1, logEntries.size());
		}
	}

	private String _serveResource(long folderId) throws Exception {
		PortletContainerTestUtil.Response response =
			PortletContainerTestUtil.request(
				ResourceURLBuilder.createResourceURL(
					_portletURLFactory.create(
						PortletContainerTestUtil.getHttpServletRequest(
							_group1, _layout),
						BookmarksPortletKeys.BOOKMARKS, _layout.getPlid(),
						PortletRequest.RESOURCE_PHASE)
				).setParameter(
					"folderId", folderId
				).setResourceID(
					"/bookmarks/info_panel"
				).buildString());

		String body = response.getBody();

		Assert.assertEquals(body, 200, response.getCode());

		return body;
	}

	@DeleteAfterTestRun
	private Group _group1;

	@DeleteAfterTestRun
	private Group _group2;

	private Layout _layout;

	@Inject
	private PortletURLFactory _portletURLFactory;

}
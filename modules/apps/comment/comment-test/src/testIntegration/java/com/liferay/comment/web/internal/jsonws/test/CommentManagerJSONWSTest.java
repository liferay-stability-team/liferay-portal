/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.comment.web.internal.jsonws.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.blogs.model.BlogsEntry;
import com.liferay.blogs.test.util.BlogsTestUtil;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.comment.CommentManager;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.RoleConstants;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.CompanyLocalService;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.Base64;
import com.liferay.portal.kernel.util.HttpComponentsUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import java.net.HttpURLConnection;
import java.net.URL;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Brian Wulbern
 */
@RunWith(Arquillian.class)
public class CommentManagerJSONWSTest {

	@ClassRule
	@Rule
	public static final LiferayIntegrationTestRule liferayIntegrationTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testHasDiscussion() throws Exception {
		Group group = GroupTestUtil.addGroup();

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		serviceContext.setAddGroupPermissions(false);
		serviceContext.setAddGuestPermissions(false);

		BlogsEntry blogsEntry = BlogsTestUtil.addEntry(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString(), serviceContext);

		_commentManager.addDiscussion(
			TestPropsValues.getUserId(), group.getGroupId(),
			BlogsEntry.class.getName(), blogsEntry.getEntryId(),
			RandomTestUtil.randomString());

		String password = RandomTestUtil.randomString();

		User user = UserTestUtil.addUser(
			_companyLocalService.getCompany(TestPropsValues.getCompanyId()),
			password);

		HttpURLConnection httpURLConnection = _getHttpURLConnection(
			blogsEntry, group, password, user);

		Assert.assertEquals(
			HttpURLConnection.HTTP_NOT_FOUND,
			httpURLConnection.getResponseCode());

		Role role = RoleTestUtil.addRole(
			RandomTestUtil.randomString(), RoleConstants.TYPE_REGULAR,
			BlogsEntry.class.getName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(user.getCompanyId()), ActionKeys.VIEW);

		_userLocalService.addRoleUser(role.getRoleId(), user);

		httpURLConnection = _getHttpURLConnection(
			blogsEntry, group, password, user);

		Assert.assertEquals(
			StringPool.TRUE,
			StringUtil.read(httpURLConnection.getInputStream()));

		_groupLocalService.deleteGroup(group);
		_roleLocalService.deleteRole(role);
		_userLocalService.deleteUser(user);
	}

	private HttpURLConnection _getHttpURLConnection(
			BlogsEntry blogsEntry, Group group, String password, User user)
		throws Exception {

		String urlString =
			"http://localhost:" + PortalUtil.getPortalServerPort(false) +
				"/api/jsonws/comment.commentmanagerjsonws/has-discussion";

		urlString = HttpComponentsUtil.addParameter(
			urlString, "groupId", group.getGroupId());
		urlString = HttpComponentsUtil.addParameter(
			urlString, "className", BlogsEntry.class.getName());
		urlString = HttpComponentsUtil.addParameter(
			urlString, "classPK", blogsEntry.getEntryId());

		URL url = new URL(urlString);

		HttpURLConnection httpURLConnection =
			(HttpURLConnection)url.openConnection();

		String credentials = user.getEmailAddress() + ":" + password;

		httpURLConnection.setRequestMethod("GET");
		httpURLConnection.setRequestProperty(
			"Authorization", "Basic " + Base64.encode(credentials.getBytes()));

		return httpURLConnection;
	}

	@Inject
	private CommentManager _commentManager;

	@Inject
	private CompanyLocalService _companyLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}
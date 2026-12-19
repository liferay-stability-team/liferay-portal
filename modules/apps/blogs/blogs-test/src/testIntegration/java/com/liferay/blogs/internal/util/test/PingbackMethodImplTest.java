/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.blogs.internal.util.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.blogs.constants.BlogsPortletKeys;
import com.liferay.blogs.model.BlogsEntry;
import com.liferay.blogs.test.util.BlogsTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.comment.CommentManager;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.PortletLocalService;
import com.liferay.portal.kernel.service.ResourcePermissionLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.Http;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.ProxyUtil;
import com.liferay.portal.kernel.xmlrpc.Method;
import com.liferay.portal.kernel.xmlrpc.Response;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import org.junit.After;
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
public class PingbackMethodImplTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		LayoutTestUtil.addPortletToLayout(
			LayoutTestUtil.addTypePortletLayout(_group),
			BlogsPortletKeys.BLOGS);

		_originalHttp = ReflectionTestUtil.getAndSetFieldValue(
			_method, "_http",
			(Http)ProxyUtil.newProxyInstance(
				Http.class.getClassLoader(), new Class<?>[] {Http.class},
				(proxy, method, arguments) -> {
					String methodName = method.getName();

					if (methodName.equals("URLtoString")) {
						return _sourceHTML;
					}

					return null;
				}));
	}

	@After
	public void tearDown() {
		ReflectionTestUtil.setFieldValue(_method, "_http", _originalHttp);
	}

	@Test
	public void testExecute() throws Exception {

		// Approved entry

		BlogsEntry blogsEntry = _addBlogsEntry(true);

		Response response = _execute(blogsEntry);

		Assert.assertEquals("Pingback accepted", response.getDescription());

		Assert.assertEquals(
			1,
			_commentManager.getCommentsCount(
				BlogsEntry.class.getName(), blogsEntry.getEntryId()));

		// Approved entry without guest view permission

		blogsEntry = _addBlogsEntry(true);

		Role guestRole = _roleLocalService.getRole(
			TestPropsValues.getCompanyId(), RoleConstants.GUEST);

		_resourcePermissionLocalService.removeResourcePermission(
			TestPropsValues.getCompanyId(), BlogsEntry.class.getName(),
			ResourceConstants.SCOPE_INDIVIDUAL,
			String.valueOf(blogsEntry.getEntryId()), guestRole.getRoleId(),
			ActionKeys.VIEW);

		_execute(blogsEntry);

		Assert.assertEquals(
			0,
			_commentManager.getCommentsCount(
				BlogsEntry.class.getName(), blogsEntry.getEntryId()));

		// Draft entry

		blogsEntry = _addBlogsEntry(false);

		_execute(blogsEntry);

		Assert.assertEquals(
			0,
			_commentManager.getCommentsCount(
				BlogsEntry.class.getName(), blogsEntry.getEntryId()));
	}

	private BlogsEntry _addBlogsEntry(boolean approved) throws Exception {
		return BlogsTestUtil.addEntryWithWorkflow(
			TestPropsValues.getUserId(), RandomTestUtil.randomString(),
			approved,
			ServiceContextTestUtil.getServiceContext(
				_group.getGroupId(), TestPropsValues.getUserId()));
	}

	private Response _execute(BlogsEntry blogsEntry) throws Exception {
		Portlet portlet = _portletLocalService.getPortletById(
			BlogsPortletKeys.BLOGS);

		String targetURI = StringBundler.concat(
			_portal.getLayoutFullURL(
				_group.getGroupId(), BlogsPortletKeys.BLOGS),
			Portal.FRIENDLY_URL_SEPARATOR, portlet.getFriendlyURLMapping(),
			StringPool.SLASH, blogsEntry.getEntryId());

		_sourceHTML = StringBundler.concat(
			"<html><body><p>", RandomTestUtil.randomString(), "</p><a href=\"",
			targetURI, "\">link</a></body></html>");

		Assert.assertTrue(
			_method.setArguments(
				new Object[] {
					"http://203.0.113.1/" + RandomTestUtil.randomString(),
					targetURI
				}));

		return _method.execute(TestPropsValues.getCompanyId());
	}

	@Inject
	private CommentManager _commentManager;

	@DeleteAfterTestRun
	private Group _group;

	@Inject(
		filter = "component.name=com.liferay.blogs.internal.util.PingbackMethodImpl",
		type = Method.class
	)
	private Method _method;

	private Http _originalHttp;

	@Inject
	private Portal _portal;

	@Inject
	private PortletLocalService _portletLocalService;

	@Inject
	private ResourcePermissionLocalService _resourcePermissionLocalService;

	@Inject
	private RoleLocalService _roleLocalService;

	private String _sourceHTML;

}
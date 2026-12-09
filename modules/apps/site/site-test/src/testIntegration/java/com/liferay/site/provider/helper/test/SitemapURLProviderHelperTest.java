/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.site.provider.helper.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.seo.service.LayoutSEOEntryLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserGroup;
import com.liferay.portal.kernel.model.impl.VirtualLayout;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.UserGroupLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserGroupTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.site.provider.helper.SitemapURLProviderHelper;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Tejesh Boggavarapu
 */
@RunWith(Arquillian.class)
public class SitemapURLProviderHelperTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testIsExcludeLayoutFromSitemap() throws Exception {
		Group group = GroupTestUtil.addGroup();
		User user = UserTestUtil.addUser();
		UserGroup userGroup = UserGroupTestUtil.addUserGroup();

		try {

			// Layout

			Assert.assertTrue(
				_sitemapURLProviderHelper.isExcludeLayoutFromSitemap(
					_addLayout(true, user.getGroup(), false)));

			// Site layout

			Assert.assertFalse(
				_sitemapURLProviderHelper.isExcludeLayoutFromSitemap(
					new VirtualLayout(
						_addLayout(true, group, false), user.getGroup())));

			// User group layout

			Assert.assertTrue(
				_sitemapURLProviderHelper.isExcludeLayoutFromSitemap(
					new VirtualLayout(
						_addLayout(true, userGroup.getGroup(), false),
						user.getGroup())));

			// User group layout with canonical URL disabled

			Assert.assertFalse(
				_sitemapURLProviderHelper.isExcludeLayoutFromSitemap(
					new VirtualLayout(
						_addLayout(false, userGroup.getGroup(), false),
						user.getGroup())));

			// User group layout without layout SEO entry

			Assert.assertFalse(
				_sitemapURLProviderHelper.isExcludeLayoutFromSitemap(
					new VirtualLayout(
						LayoutTestUtil.addTypePortletLayout(
							userGroup.getGroup()),
						user.getGroup())));

			// User group private layout

			Assert.assertTrue(
				_sitemapURLProviderHelper.isExcludeLayoutFromSitemap(
					new VirtualLayout(
						_addLayout(true, userGroup.getGroup(), true),
						user.getGroup())));
		}
		finally {
			_groupLocalService.deleteGroup(group);
			_userLocalService.deleteUser(user);
			_userGroupLocalService.deleteUserGroup(userGroup);
		}
	}

	private Layout _addLayout(
			boolean canonicalURLEnabled, Group group, boolean privateLayout)
		throws Exception {

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			group, privateLayout);

		_layoutSEOEntryLocalService.updateLayoutSEOEntry(
			TestPropsValues.getUserId(), group.getGroupId(),
			layout.isPrivateLayout(), layout.getLayoutId(), canonicalURLEnabled,
			Collections.singletonMap(
				LocaleUtil.getDefault(),
				"https://" + RandomTestUtil.randomString()),
			ServiceContextTestUtil.getServiceContext(group.getGroupId()));

		return layout;
	}

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private LayoutSEOEntryLocalService _layoutSEOEntryLocalService;

	@Inject
	private SitemapURLProviderHelper _sitemapURLProviderHelper;

	@Inject
	private UserGroupLocalService _userGroupLocalService;

	@Inject
	private UserLocalService _userLocalService;

}
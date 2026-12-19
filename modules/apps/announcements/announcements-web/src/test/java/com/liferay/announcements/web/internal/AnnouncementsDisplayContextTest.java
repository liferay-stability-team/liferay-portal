/**
 * SPDX-FileCopyrightText: (c) 2024 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.announcements.web.internal;

import com.liferay.announcements.constants.AnnouncementsPortletKeys;
import com.liferay.announcements.web.internal.display.context.AnnouncementsDisplayContext;
import com.liferay.announcements.web.internal.display.context.helper.AnnouncementsRequestHelper;
import com.liferay.portal.json.JSONFactoryImpl;
import com.liferay.portal.kernel.json.JSONFactoryUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.service.permission.GroupPermissionUtil;
import com.liferay.portal.kernel.service.permission.PortletPermissionUtil;
import com.liferay.portal.kernel.test.portlet.MockPortletPreferences;
import com.liferay.portal.kernel.test.portlet.MockRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockRenderResponse;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;
import com.liferay.segments.SegmentsEntryRetriever;
import com.liferay.segments.configuration.provider.SegmentsConfigurationProvider;
import com.liferay.segments.context.RequestContextMapper;

import java.util.LinkedHashMap;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

import org.springframework.mock.web.MockHttpServletRequest;

/**
 * @author Jürgen Kappler
 */
public class AnnouncementsDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		JSONFactoryUtil jsonFactoryUtil = new JSONFactoryUtil();

		jsonFactoryUtil.setJSONFactory(new JSONFactoryImpl());

		_groupLocalServiceUtilMockedStatic = Mockito.mockStatic(
			GroupLocalServiceUtil.class);
		_groupPermissionUtilMockedStatic = Mockito.mockStatic(
			GroupPermissionUtil.class);
		_portalUtilMockedStatic = Mockito.mockStatic(PortalUtil.class);
		_portletPermissionUtilMockedStatic = Mockito.mockStatic(
			PortletPermissionUtil.class);
		_roleLocalServiceUtilMockedStatic = Mockito.mockStatic(
			RoleLocalServiceUtil.class);
	}

	@After
	public void tearDown() {
		_groupLocalServiceUtilMockedStatic.close();
		_groupPermissionUtilMockedStatic.close();
		_portalUtilMockedStatic.close();
		_portletPermissionUtilMockedStatic.close();
		_roleLocalServiceUtilMockedStatic.close();
	}

	@Test
	public void testGetAnnouncementScopes() throws Exception {
		long companyId = RandomTestUtil.randomLong();

		Group group = _mockGroup(companyId);
		Role role = _mockRole(companyId);

		MockPortletPreferences mockPortletPreferences =
			new MockPortletPreferences();

		mockPortletPreferences.setValue(
			"customizeAnnouncementsDisplayed", "true");
		mockPortletPreferences.setValue(
			"selectedScopeGroupExternalReferenceCodes",
			_toJSON(group.getExternalReferenceCode()));
		mockPortletPreferences.setValue(
			"selectedScopeRoleExternalReferenceCodes",
			_toJSON(role.getExternalReferenceCode()));

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		Group requestGroup = _mockGroup(companyId);

		mockHttpServletRequest.setParameter(
			"selectedScopeGroupExternalReferenceCodes",
			_toJSON(requestGroup.getExternalReferenceCode()));

		Role requestRole = _mockRole(companyId);

		mockHttpServletRequest.setParameter(
			"selectedScopeRoleExternalReferenceCodes",
			_toJSON(requestRole.getExternalReferenceCode()));

		long groupClassNameId = RandomTestUtil.randomLong();

		_portalUtilMockedStatic.when(
			() -> PortalUtil.getClassNameId(Group.class.getName())
		).thenReturn(
			groupClassNameId
		);

		long roleClassNameId = RandomTestUtil.randomLong();

		_portalUtilMockedStatic.when(
			() -> PortalUtil.getClassNameId(Role.class.getName())
		).thenReturn(
			roleClassNameId
		);

		AnnouncementsDisplayContext announcementsDisplayContext =
			_getAnnouncementsDisplayContext(
				companyId, mockHttpServletRequest, mockPortletPreferences);

		LinkedHashMap<Long, long[]> announcementScopes =
			announcementsDisplayContext.getAnnouncementScopes();

		Assert.assertArrayEquals(new long[] {0}, announcementScopes.get(0L));
		Assert.assertArrayEquals(
			new long[] {group.getGroupId()},
			announcementScopes.get(groupClassNameId));
		Assert.assertArrayEquals(
			new long[] {role.getRoleId()},
			announcementScopes.get(roleClassNameId));
		Assert.assertEquals(
			announcementScopes.toString(), 3, announcementScopes.size());
	}

	@Test
	public void testHasAddAnnouncementsEntryPermission() {
		_testHasAddAnnouncementsEntryPermission(false, false, false);
		_testHasAddAnnouncementsEntryPermission(true, false, true);
		_testHasAddAnnouncementsEntryPermission(true, true, false);
	}

	@Test
	public void testIsCustomizeAnnouncementsDisplayed() throws Exception {
		_testIsCustomizeAnnouncementsDisplayed(false, "false", "true");
		_testIsCustomizeAnnouncementsDisplayed(true, "true", "false");
		_testIsCustomizeAnnouncementsDisplayed(true, null, "false");
	}

	private AnnouncementsDisplayContext _getAnnouncementsDisplayContext(
		long companyId, MockHttpServletRequest mockHttpServletRequest,
		MockPortletPreferences mockPortletPreferences) {

		AnnouncementsRequestHelper announcementsRequestHelper = Mockito.mock(
			AnnouncementsRequestHelper.class);

		Mockito.when(
			announcementsRequestHelper.getCompanyId()
		).thenReturn(
			companyId
		);

		Layout layout = Mockito.mock(Layout.class);

		Mockito.when(
			layout.getGroup()
		).thenReturn(
			Mockito.mock(Group.class)
		);

		Mockito.when(
			announcementsRequestHelper.getLayout()
		).thenReturn(
			layout
		);

		Mockito.when(
			announcementsRequestHelper.getPortletName()
		).thenReturn(
			AnnouncementsPortletKeys.ANNOUNCEMENTS
		);

		Mockito.when(
			announcementsRequestHelper.getPortletPreferences()
		).thenReturn(
			mockPortletPreferences
		);

		Mockito.when(
			announcementsRequestHelper.getRequest()
		).thenReturn(
			mockHttpServletRequest
		);

		Mockito.when(
			announcementsRequestHelper.getScopeGroup()
		).thenReturn(
			Mockito.mock(Group.class)
		);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, Mockito.mock(ThemeDisplay.class));

		return new AnnouncementsDisplayContext(
			announcementsRequestHelper, mockHttpServletRequest,
			AnnouncementsPortletKeys.ANNOUNCEMENTS, new MockRenderRequest(),
			new MockRenderResponse(), Mockito.mock(RequestContextMapper.class),
			Mockito.mock(SegmentsEntryRetriever.class),
			Mockito.mock(SegmentsConfigurationProvider.class));
	}

	private Group _mockGroup(long companyId) {
		Group group = Mockito.mock(Group.class);

		String externalReferenceCode = RandomTestUtil.randomString();

		Mockito.when(
			group.getExternalReferenceCode()
		).thenReturn(
			externalReferenceCode
		);

		long groupId = RandomTestUtil.randomLong();

		Mockito.when(
			group.getGroupId()
		).thenReturn(
			groupId
		);

		_groupLocalServiceUtilMockedStatic.when(
			() -> GroupLocalServiceUtil.getGroupByExternalReferenceCode(
				externalReferenceCode, companyId)
		).thenReturn(
			group
		);

		return group;
	}

	private Role _mockRole(long companyId) {
		Role role = Mockito.mock(Role.class);

		String externalReferenceCode = RandomTestUtil.randomString();

		Mockito.when(
			role.getExternalReferenceCode()
		).thenReturn(
			externalReferenceCode
		);

		long roleId = RandomTestUtil.randomLong();

		Mockito.when(
			role.getRoleId()
		).thenReturn(
			roleId
		);

		_roleLocalServiceUtilMockedStatic.when(
			() -> RoleLocalServiceUtil.getRoleByExternalReferenceCode(
				externalReferenceCode, companyId)
		).thenReturn(
			role
		);

		return role;
	}

	private void _testHasAddAnnouncementsEntryPermission(
		boolean hasAddAnnouncementsEntryPermission, boolean hasGroupPermission,
		boolean hasPortletPermission) {

		PermissionChecker permissionChecker = Mockito.mock(
			PermissionChecker.class);

		long scopeGroupId = RandomTestUtil.randomLong();

		_groupPermissionUtilMockedStatic.when(
			() -> GroupPermissionUtil.contains(
				permissionChecker, scopeGroupId,
				ActionKeys.MANAGE_ANNOUNCEMENTS)
		).thenReturn(
			hasGroupPermission
		);

		_portletPermissionUtilMockedStatic.when(
			() -> PortletPermissionUtil.hasControlPanelAccessPermission(
				permissionChecker, scopeGroupId,
				AnnouncementsPortletKeys.ANNOUNCEMENTS_ADMIN)
		).thenReturn(
			hasPortletPermission
		);

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		ThemeDisplay themeDisplay = Mockito.mock(ThemeDisplay.class);

		Mockito.when(
			themeDisplay.getPermissionChecker()
		).thenReturn(
			permissionChecker
		);

		Mockito.when(
			themeDisplay.getScopeGroupId()
		).thenReturn(
			scopeGroupId
		);

		mockHttpServletRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		AnnouncementsDisplayContext announcementsDisplayContext =
			new AnnouncementsDisplayContext(
				Mockito.mock(AnnouncementsRequestHelper.class),
				mockHttpServletRequest, RandomTestUtil.randomString(),
				new MockRenderRequest(), new MockRenderResponse(),
				Mockito.mock(RequestContextMapper.class),
				Mockito.mock(SegmentsEntryRetriever.class),
				Mockito.mock(SegmentsConfigurationProvider.class));

		Assert.assertEquals(
			hasAddAnnouncementsEntryPermission,
			announcementsDisplayContext.hasAddAnnouncementsEntryPermission());
	}

	private void _testIsCustomizeAnnouncementsDisplayed(
			boolean customizeAnnouncementsDisplayed, String preferencesValue,
			String requestValue)
		throws Exception {

		MockHttpServletRequest mockHttpServletRequest =
			new MockHttpServletRequest();

		mockHttpServletRequest.setParameter(
			"customizeAnnouncementsDisplayed", requestValue);

		MockPortletPreferences mockPortletPreferences =
			new MockPortletPreferences();

		if (preferencesValue != null) {
			mockPortletPreferences.setValue(
				"customizeAnnouncementsDisplayed", preferencesValue);
		}

		AnnouncementsDisplayContext announcementsDisplayContext =
			_getAnnouncementsDisplayContext(
				RandomTestUtil.randomLong(), mockHttpServletRequest,
				mockPortletPreferences);

		Assert.assertEquals(
			customizeAnnouncementsDisplayed,
			announcementsDisplayContext.isCustomizeAnnouncementsDisplayed());
	}

	private String _toJSON(String externalReferenceCode) {
		return "[\"" + externalReferenceCode + "\"]";
	}

	private MockedStatic<GroupLocalServiceUtil>
		_groupLocalServiceUtilMockedStatic;
	private MockedStatic<GroupPermissionUtil> _groupPermissionUtilMockedStatic;
	private MockedStatic<PortalUtil> _portalUtilMockedStatic;
	private MockedStatic<PortletPermissionUtil>
		_portletPermissionUtilMockedStatic;
	private MockedStatic<RoleLocalServiceUtil>
		_roleLocalServiceUtilMockedStatic;

}
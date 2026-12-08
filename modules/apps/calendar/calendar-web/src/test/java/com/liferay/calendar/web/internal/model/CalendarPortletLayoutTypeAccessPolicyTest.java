/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.calendar.web.internal.model;

import com.liferay.calendar.constants.CalendarPortletKeys;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.Portlet;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.service.permission.PortletPermissionUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Sai Tejesh
 */
public class CalendarPortletLayoutTypeAccessPolicyTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		PortalUtil portalUtil = new PortalUtil();

		portalUtil.setPortal(Mockito.mock(Portal.class));
	}

	@Test
	public void testCheckAccessAllowedToPortlet() throws Exception {
		try (MockedStatic<PortletPermissionUtil>
				portletPermissionUtilMockedStatic = Mockito.mockStatic(
					PortletPermissionUtil.class)) {

			portletPermissionUtilMockedStatic.when(
				() -> PortletPermissionUtil.hasAccessPermission(
					Mockito.any(), Mockito.anyLong(), Mockito.any(),
					Mockito.any(), Mockito.any())
			).thenReturn(
				true
			);

			_testCheckAccessAllowedToPortlet(
				false, CalendarPortletKeys.CALENDAR, Boolean.TRUE,
				CalendarPortletKeys.CALENDAR, false);
			_testCheckAccessAllowedToPortlet(
				false, CalendarPortletKeys.CALENDAR, null,
				CalendarPortletKeys.CALENDAR, false);
			_testCheckAccessAllowedToPortlet(
				false, PortletIdCodec.encode(CalendarPortletKeys.CALENDAR),
				Boolean.TRUE, CalendarPortletKeys.CALENDAR, false);
			_testCheckAccessAllowedToPortlet(
				true, CalendarPortletKeys.CALENDAR, null,
				CalendarPortletKeys.CALENDAR, true);

			String portletId = RandomTestUtil.randomString();

			_testCheckAccessAllowedToPortlet(
				true, portletId, Boolean.TRUE, portletId, false);
		}
	}

	private void _testCheckAccessAllowedToPortlet(
			boolean expectedAccessAllowed, String portletId,
			Boolean renderPortletResource, String rootPortletId,
			boolean signedIn)
		throws Exception {

		HttpServletRequest httpServletRequest = Mockito.mock(
			HttpServletRequest.class);

		Portlet portlet = Mockito.mock(Portlet.class);

		ThemeDisplay themeDisplay = Mockito.mock(ThemeDisplay.class);

		Mockito.when(
			themeDisplay.isSignedIn()
		).thenReturn(
			signedIn
		);

		Mockito.when(
			httpServletRequest.getAttribute(WebKeys.THEME_DISPLAY)
		).thenReturn(
			themeDisplay
		);

		Mockito.when(
			httpServletRequest.getAttribute(WebKeys.RENDER_PORTLET_RESOURCE)
		).thenReturn(
			renderPortletResource
		);

		Mockito.when(
			portlet.getPortletId()
		).thenReturn(
			portletId
		);

		Mockito.when(
			portlet.getRootPortletId()
		).thenReturn(
			rootPortletId
		);

		try {
			_calendarPortletLayoutTypeAccessPolicy.checkAccessAllowedToPortlet(
				httpServletRequest, Mockito.mock(Layout.class), portlet);

			Assert.assertTrue(expectedAccessAllowed);
		}
		catch (PrincipalException.MustHavePermission principalException) {
			Assert.assertFalse(expectedAccessAllowed);
		}
	}

	private final CalendarPortletLayoutTypeAccessPolicy
		_calendarPortletLayoutTypeAccessPolicy =
			new CalendarPortletLayoutTypeAccessPolicy();

}
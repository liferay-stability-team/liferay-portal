/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.headless.user.notification.resource.v1_0.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.headless.user.notification.client.dto.v1_0.UserNotification;
import com.liferay.headless.user.notification.client.pagination.Pagination;
import com.liferay.headless.user.notification.client.resource.v1_0.UserNotificationResource;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.UserNotificationEvent;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.notifications.NotificationEvent;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.UserNotificationEventLocalService;
import com.liferay.portal.kernel.test.rule.DataGuard;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.test.rule.Inject;

import java.util.Date;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Carlos Correa
 */
@DataGuard(scope = DataGuard.Scope.METHOD)
@RunWith(Arquillian.class)
public class UserNotificationResourceTest
	extends BaseUserNotificationResourceTestCase {

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_irrelevantUser = UserTestUtil.addGroupAdminUser(irrelevantGroup);
		_testUser = UserTestUtil.addGroupAdminUser(testGroup);

		_addRequestingUser();
	}

	@Override
	@Test
	public void testGetUserNotification() throws Exception {
		super.testGetUserNotification();

		_testGetUserNotificationWithPermission();
		_testGetUserNotificationWithRecipient();
	}

	@Override
	protected String[] getAdditionalAssertFieldNames() {
		return new String[] {"read"};
	}

	@Override
	protected UserNotification
			testGetMyUserNotificationsPage_addUserNotification(
				UserNotification userNotification)
		throws Exception {

		return _addUserNotification(
			false, testGroup.getCreatorUserId(), userNotification);
	}

	@Override
	protected UserNotification
			testGetUserAccountUserNotificationsPage_addUserNotification(
				Long userAccountId, UserNotification userNotification)
		throws Exception {

		return _addUserNotification(false, userAccountId, userNotification);
	}

	@Override
	protected Long
			testGetUserAccountUserNotificationsPage_getIrrelevantUserAccountId()
		throws Exception {

		return _irrelevantUser.getUserId();
	}

	@Override
	protected Long testGetUserAccountUserNotificationsPage_getUserAccountId()
		throws Exception {

		return _testUser.getUserId();
	}

	@Override
	protected UserNotification testGetUserNotification_addUserNotification()
		throws Exception {

		return _addUserNotification(false);
	}

	@Override
	protected UserNotification
			testGraphQLGetUserNotification_addUserNotification()
		throws Exception {

		return _addUserNotification(false);
	}

	@Override
	protected UserNotification testPutUserNotificationRead_addUserNotification()
		throws Exception {

		return _addUserNotification(true);
	}

	@Override
	protected UserNotification
			testPutUserNotificationUnread_addUserNotification()
		throws Exception {

		return _addUserNotification(false);
	}

	private void _addRequestingUser() throws Exception {
		_requestingUser = UserTestUtil.addUser(
			testCompany.getCompanyId(), TestPropsValues.getUserId(),
			RandomTestUtil.randomString(),
			RandomTestUtil.randomString() + "@liferay.com",
			RandomTestUtil.randomString(), LocaleUtil.getDefault(),
			RandomTestUtil.randomString(), RandomTestUtil.randomString(),
			new long[] {TestPropsValues.getGroupId()},
			ServiceContextTestUtil.getServiceContext());

		UserNotificationResource.Builder builder =
			UserNotificationResource.builder();

		_requestingUserNotificationResource = builder.authentication(
			_requestingUser.getEmailAddress(),
			_requestingUser.getPasswordUnencrypted()
		).endpoint(
			testCompany.getVirtualHostname(),
			PortalUtil.getPortalServerPort(false), "http"
		).locale(
			LocaleUtil.getDefault()
		).build();

		_requestingUser.setEmailAddressVerified(true);

		_requestingUser = _userLocalService.updateUser(_requestingUser);
	}

	private UserNotification _addUserNotification(boolean read)
		throws Exception {

		return _addUserNotification(read, _testUser.getUserId(), null);
	}

	private UserNotification _addUserNotification(
			boolean read, long userId, UserNotification userNotification)
		throws Exception {

		Date date = RandomTestUtil.nextDate();

		if (userNotification != null) {
			date = userNotification.getDateCreated();
		}

		UserNotificationEvent userNotificationEvent =
			_userNotificationEventLocalService.addUserNotificationEvent(
				userId,
				new NotificationEvent(
					date.getTime(), RandomTestUtil.randomString(),
					_jsonFactory.createJSONObject()));

		if (read) {
			userNotificationEvent =
				_userNotificationEventLocalService.updateUserNotificationEvent(
					userNotificationEvent.getUuid(),
					userNotificationEvent.getCompanyId(), read);
		}

		return userNotificationResource.getUserNotification(
			userNotificationEvent.getUserNotificationEventId());
	}

	private void _assertHttpResponseStatusCode(
			int expectedHttpResponseStatusCode, long userId,
			UserNotification userNotification,
			UserNotificationResource userNotificationResource)
		throws Exception {

		assertHttpResponseStatusCode(
			expectedHttpResponseStatusCode,
			userNotificationResource.
				getUserAccountUserNotificationsPageHttpResponse(
					userId, null, null, Pagination.of(1, 10), null));

		if (userNotification != null) {
			assertHttpResponseStatusCode(
				expectedHttpResponseStatusCode,
				userNotificationResource.getUserNotificationHttpResponse(
					userNotification.getId()));
		}
	}

	private void _testGetUserNotificationWithPermission() throws Exception {
		User user = UserTestUtil.addUser();

		_assertHttpResponseStatusCode(
			404, user.getUserId(), null, _requestingUserNotificationResource);

		UserNotification userNotification = _addUserNotification(
			false, user.getUserId(), null);

		_assertHttpResponseStatusCode(
			404, user.getUserId(), userNotification,
			_requestingUserNotificationResource);

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		_userLocalService.addRoleUser(
			role.getRoleId(), _requestingUser.getUserId());

		RoleTestUtil.addResourcePermission(
			role, User.class.getName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(testCompany.getCompanyId()), ActionKeys.VIEW);

		_assertHttpResponseStatusCode(
			404, user.getUserId(), userNotification,
			_requestingUserNotificationResource);

		RoleTestUtil.addResourcePermission(
			role, User.class.getName(), ResourceConstants.SCOPE_COMPANY,
			String.valueOf(testCompany.getCompanyId()), ActionKeys.UPDATE);

		User companyAdminUser = UserTestUtil.addCompanyAdminUser(testCompany);

		UserNotification companyAdminUserNotification = _addUserNotification(
			false, companyAdminUser.getUserId(), null);

		_assertHttpResponseStatusCode(
			200, user.getUserId(), userNotification,
			_requestingUserNotificationResource);
		_assertHttpResponseStatusCode(
			404, companyAdminUser.getUserId(), companyAdminUserNotification,
			_requestingUserNotificationResource);
	}

	private void _testGetUserNotificationWithRecipient() throws Exception {
		_assertHttpResponseStatusCode(
			200, _requestingUser.getUserId(),
			_addUserNotification(false, _requestingUser.getUserId(), null),
			_requestingUserNotificationResource);
	}

	private User _irrelevantUser;

	@Inject
	private JSONFactory _jsonFactory;

	private User _requestingUser;
	private UserNotificationResource _requestingUserNotificationResource;
	private User _testUser;

	@Inject
	private UserLocalService _userLocalService;

	@Inject
	private UserNotificationEventLocalService
		_userNotificationEventLocalService;

}
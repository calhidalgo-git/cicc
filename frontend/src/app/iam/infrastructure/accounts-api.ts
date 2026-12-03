import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import { BaseApi } from '../../shared/infrastructure/base-api';
import { environment } from '../../../environments/environment';
import { Role } from '../domain/model/role.entity';
import { UserAccount } from '../domain/model/user-account.entity';
import { UserResource } from './users-response';

/** GET /api/v1/roles */
export interface RoleResource {
  id: number;
  name: string;
  permissions: string[];
}

/** Body of POST /api/v1/users */
export interface CreateUserResource {
  username: string;
  password: string;
  fullName: string;
  roles: string[];
}

/** Body of PUT /api/v1/users/me/password */
export interface ChangePasswordResource {
  currentPassword: string;
  newPassword: string;
}

/** Accounts, roles and the own password: what an administrator manages, plus the password of anyone. */
@Injectable({
  providedIn: 'root',
})
export class AccountsApi extends BaseApi {
  readonly #users = `${environment.platformProviderApiBaseUrl}${environment.platformProviderUsersEndpointPath}`;
  readonly #roles = `${environment.platformProviderApiBaseUrl}${environment.platformProviderRolesEndpointPath}`;

  getUsers(): Observable<UserAccount[]> {
    return this.http
      .get<UserResource[]>(this.#users)
      .pipe(map((resources) => resources.map((resource) => this.#toAccount(resource))));
  }

  createUser(body: CreateUserResource): Observable<UserAccount> {
    return this.http.post<UserResource>(this.#users, body).pipe(map((resource) => this.#toAccount(resource)));
  }

  setActivation(userId: number, active: boolean): Observable<UserAccount> {
    return this.http
      .put<UserResource>(`${this.#users}/${userId}/activation`, { active })
      .pipe(map((resource) => this.#toAccount(resource)));
  }

  getRoles(): Observable<Role[]> {
    return this.http
      .get<RoleResource[]>(this.#roles)
      .pipe(map((resources) => resources.map((resource) => new Role({ ...resource, permissions: resource.permissions ?? [] }))));
  }

  changePassword(body: ChangePasswordResource): Observable<void> {
    return this.http.put<void>(`${this.#users}/me/password`, body);
  }

  #toAccount(resource: UserResource): UserAccount {
    return new UserAccount({
      id: resource.id,
      username: resource.username,
      fullName: resource.fullName ?? '',
      active: resource.active ?? true,
      roles: resource.roles ?? [],
      permissions: resource.permissions ?? [],
    });
  }
}

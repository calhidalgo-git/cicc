import { BaseResource, BaseResponse } from '../../shared/infrastructure/base-response';

export interface UsersResponse extends BaseResponse {
  users: UserResource[];
}

export interface UserResource extends BaseResource {
  id: number;
  username: string;
  fullName: string;
  active?: boolean;
  roles: string[];
  permissions: string[];
}

export interface AuthenticatedUserResource extends UserResource {
  token: string;
}

export interface SignInResource {
  username: string;
  password: string;
}

import {
  BadRequestException,
  CanActivate,
  ExecutionContext,
  ForbiddenException,
  Injectable,
  SetMetadata,
  UnauthorizedException,
} from '@nestjs/common';
import { Reflector } from '@nestjs/core';
import { JwtService } from '@nestjs/jwt';

export const ROLES_KEY = 'vgo_roles';
export const Roles = (...roles: string[]) => SetMetadata(ROLES_KEY, roles);

export function assertValidStreamUrl(url: string, fieldName = 'streamUrl'): void {
  if (!url || typeof url !== 'string') {
    throw new BadRequestException(`${fieldName} is required`);
  }
  let parsed: URL;
  try {
    parsed = new URL(url.trim());
  } catch {
    throw new BadRequestException(`${fieldName} must be a valid HTTP/HTTPS URL`);
  }
  if (!['http:', 'https:'].includes(parsed.protocol)) {
    throw new BadRequestException(`${fieldName} must use http or https`);
  }
  const host = parsed.hostname.toLowerCase();
  if (host === '169.254.169.254' || host.endsWith('.internal')) {
    throw new BadRequestException(`${fieldName} points to a disallowed internal host`);
  }
}

@Injectable()
export class JwtAuthGuard implements CanActivate {
  constructor(private readonly jwtService: JwtService) {}

  async canActivate(context: ExecutionContext): Promise<boolean> {
    const req = context.switchToHttp().getRequest();
    const authHeader: string | undefined = req.headers['authorization'];
    if (!authHeader || !authHeader.startsWith('Bearer ')) {
      throw new UnauthorizedException('Missing Bearer token');
    }
    const token = authHeader.slice(7).trim();
    try {
      const payload = await this.jwtService.verifyAsync(token, {
        secret: process.env.JWT_SECRET || 'vgo-dev-jwt-secret-change-in-prod',
      });
      req.user = payload;
      return true;
    } catch {
      throw new UnauthorizedException('Invalid or expired JWT');
    }
  }
}

@Injectable()
export class RolesGuard implements CanActivate {
  constructor(private readonly reflector: Reflector) {}

  canActivate(context: ExecutionContext): boolean {
    const requiredRoles = this.reflector.getAllAndOverride<string[]>(ROLES_KEY, [
      context.getHandler(),
      context.getClass(),
    ]);
    if (!requiredRoles || requiredRoles.length === 0) return true;
    const req = context.switchToHttp().getRequest();
    const userRole: string = req.user?.role || '';
    if (userRole === 'SUPER_ADMIN' || requiredRoles.includes(userRole)) {
      return true;
    }
    throw new ForbiddenException(`Role ${userRole || 'UNKNOWN'} lacks permission`);
  }
}

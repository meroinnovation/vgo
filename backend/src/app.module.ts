import { Module } from '@nestjs/common';
import { JwtModule } from '@nestjs/jwt';
import { AuthController } from './auth/auth.controller';
import { JwtAuthGuard, RolesGuard } from './auth/jwt-rbac.guard';
import { ChannelsController } from './channels/channels.controller';
import { DatabaseService } from './database/database.service';
import { EpgController } from './epg/epg.controller';
import { PlatformController } from './platform/platform.controller';
import { VodController } from './vod/vod.controller';

@Module({
  imports: [
    JwtModule.register({
      secret: process.env.JWT_SECRET || 'vgo-dev-jwt-secret-change-in-prod',
      signOptions: { expiresIn: '7d' },
    }),
  ],
  controllers: [
    AuthController,
    ChannelsController,
    VodController,
    EpgController,
    PlatformController,
  ],
  providers: [DatabaseService, JwtAuthGuard, RolesGuard],
})
export class AppModule {}

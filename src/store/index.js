import { configureStore } from '@reduxjs/toolkit';
import cycleReducer from './slices/cycleSlice';
import authReducer from './slices/authSlice';

export const store = configureStore({
  reducer: {
    cycle: cycleReducer,
    auth: authReducer,
  },
  middleware: (getDefaultMiddleware) =>
    getDefaultMiddleware({
      serializableCheck: {
        // Safe configuration to ignore default serialization warnings for dates/timestamps
        ignoredActions: [
          'cycle/saveCycleLog/fulfilled',
          'auth/checkPremiumStatus/fulfilled',
          'auth/togglePremiumSubscription/fulfilled'
        ],
        ignoredActionPaths: [
          'payload.updatedAt',
          'payload.premiumExpiry'
        ],
        ignoredPaths: [
          'cycle.logs.updatedAt',
          'auth.premiumExpiry'
        ],
      },
    }),
});

export default store;

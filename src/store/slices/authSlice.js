import { createSlice, createAsyncThunk } from '@reduxjs/toolkit';
import AsyncStorage from '@react-native-async-storage/async-storage';
import { getDatabase } from '../../db/schema';

/**
 * Thunk to verify premium subscription status and retrieve local privacy auth settings.
 * Securely reads parameters from SQLite and AsyncStorage with clear exception boundaries.
 */
export const checkPremiumStatus = createAsyncThunk(
  'auth/checkPremiumStatus',
  async (_, { rejectWithValue }) => {
    try {
      const db = getDatabase();
      
      // Query subscription value in sqlite database
      const [premiumResult] = await db.executeSql(
        "SELECT value FROM user_meta WHERE key = 'is_premium' LIMIT 1;"
      );
      
      let isPremium = false;
      if (premiumResult.rows.length > 0) {
        isPremium = premiumResult.rows.item(0).value === 'true';
      }

      // Query premium expiry date
      const [expiryResult] = await db.executeSql(
        "SELECT value FROM user_meta WHERE key = 'premium_expiry' LIMIT 1;"
      );
      
      let premiumExpiry = null;
      if (expiryResult.rows.length > 0) {
        premiumExpiry = expiryResult.rows.item(0).value || null;
      }

      // Read local auth passcode toggle from AsyncStorage
      const localAuthVal = await AsyncStorage.getItem('@local_auth_enabled');
      const isLocalAuthEnabled = localAuthVal === 'true';

      return {
        isPremium,
        premiumExpiry,
        isLocalAuthEnabled,
      };
    } catch (error) {
      console.error("Async thunk checkPremiumStatus failed:", error);
      return rejectWithValue(error.message || "Failed to check local user subscription metadata.");
    }
  }
);

/**
 * Optional Thunk to toggle user premium subscription status (for sandbox/purchase workflows).
 */
export const togglePremiumSubscription = createAsyncThunk(
  'auth/togglePremiumSubscription',
  async (isPremium, { rejectWithValue }) => {
    try {
      const db = getDatabase();
      const valStr = isPremium ? 'true' : 'false';
      const expiryStr = isPremium ? new Date(Date.now() + 365 * 24 * 60 * 60 * 1000).toISOString() : null;

      await db.executeSql(
        "INSERT OR REPLACE INTO user_meta (key, value) VALUES ('is_premium', ?);",
        [valStr]
      );
      await db.executeSql(
        "INSERT OR REPLACE INTO user_meta (key, value) VALUES ('premium_expiry', ?);",
        [expiryStr || '']
      );

      return { isPremium, premiumExpiry: expiryStr };
    } catch (error) {
      console.error("Async thunk togglePremiumSubscription failed:", error);
      return rejectWithValue(error.message || "Failed to save subscription details into SQLite.");
    }
  }
);

/**
 * Optional Thunk to set local app passcode settings.
 */
export const saveLocalAuthToggle = createAsyncThunk(
  'auth/saveLocalAuthToggle',
  async (isLocalAuthEnabled, { rejectWithValue }) => {
    try {
      await AsyncStorage.setItem('@local_auth_enabled', isLocalAuthEnabled ? 'true' : 'false');
      return isLocalAuthEnabled;
    } catch (error) {
      console.error("Async thunk saveLocalAuthToggle failed:", error);
      return rejectWithValue(error.message || "Failed to persist local privacy configurations.");
    }
  }
);

const authSlice = createSlice({
  name: 'auth',
  initialState: {
    isPremium: false,
    isLocalAuthEnabled: false,
    premiumExpiry: null,
    status: 'idle', // 'idle' | 'loading' | 'succeeded' | 'failed'
    error: null,
  },
  reducers: {},
  extraReducers: (builder) => {
    builder
      .addCase(checkPremiumStatus.pending, (state) => {
        state.status = 'loading';
        state.error = null;
      })
      .addCase(checkPremiumStatus.fulfilled, (state, action) => {
        state.status = 'succeeded';
        state.isPremium = action.payload.isPremium;
        state.premiumExpiry = action.payload.premiumExpiry;
        state.isLocalAuthEnabled = action.payload.isLocalAuthEnabled;
      })
      .addCase(checkPremiumStatus.rejected, (state, action) => {
        state.status = 'failed';
        state.error = action.payload;
      })
      .addCase(togglePremiumSubscription.fulfilled, (state, action) => {
        state.isPremium = action.payload.isPremium;
        state.premiumExpiry = action.payload.premiumExpiry;
      })
      .addCase(saveLocalAuthToggle.fulfilled, (state, action) => {
        state.isLocalAuthEnabled = action.payload;
      });
  },
});

export default authSlice.reducer;

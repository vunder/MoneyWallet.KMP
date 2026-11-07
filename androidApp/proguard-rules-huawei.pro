# Add project specific ProGuard rules here.
# You can control the set of applied configuration files using the
# proguardFiles setting in build.gradle.
#
# For more details, see
#   http://developer.android.com/guide/developing/tools/proguard.html

# If your project uses WebView with JS, uncomment the following
# and specify the fully qualified class name to the JavaScript interface
# class:
#-keepclassmembers class fqcn.of.javascript.interface.for.webview {
#   public *;
#}

# Please add these rules to your existing keep rules in order to suppress warnings.
# This is generated automatically by the Android Gradle plugin.
-dontwarn android.telephony.HwTelephonyManager
-dontwarn com.android.org.conscrypt.OpenSSLSocketImpl
-dontwarn com.google.protobuf.AbstractMessage$Builder
-dontwarn com.google.protobuf.AbstractMessage$BuilderParent
-dontwarn com.google.protobuf.AbstractMessage
-dontwarn com.google.protobuf.AbstractMessageLite$Builder
-dontwarn com.google.protobuf.AbstractParser
-dontwarn com.google.protobuf.ByteString
-dontwarn com.google.protobuf.CodedInputStream
-dontwarn com.google.protobuf.CodedOutputStream
-dontwarn com.google.protobuf.Descriptors$Descriptor
-dontwarn com.google.protobuf.Descriptors$FieldDescriptor
-dontwarn com.google.protobuf.Descriptors$FileDescriptor
-dontwarn com.google.protobuf.Descriptors$OneofDescriptor
-dontwarn com.google.protobuf.ExtensionRegistry
-dontwarn com.google.protobuf.ExtensionRegistryLite
-dontwarn com.google.protobuf.GeneratedMessageV3$Builder
-dontwarn com.google.protobuf.GeneratedMessageV3$BuilderParent
-dontwarn com.google.protobuf.GeneratedMessageV3$FieldAccessorTable
-dontwarn com.google.protobuf.GeneratedMessageV3$UnusedPrivateParameter
-dontwarn com.google.protobuf.GeneratedMessageV3
-dontwarn com.google.protobuf.InvalidProtocolBufferException
-dontwarn com.google.protobuf.Message$Builder
-dontwarn com.google.protobuf.Message
-dontwarn com.google.protobuf.MessageLite$Builder
-dontwarn com.google.protobuf.MessageLite
-dontwarn com.google.protobuf.MessageOrBuilder
-dontwarn com.google.protobuf.Parser
-dontwarn com.google.protobuf.RepeatedFieldBuilderV3
-dontwarn com.google.protobuf.UninitializedMessageException
-dontwarn com.google.protobuf.UnknownFieldSet$Builder
-dontwarn com.google.protobuf.UnknownFieldSet
-dontwarn com.huawei.android.app.PackageManagerEx
-dontwarn com.huawei.android.os.BuildEx$VERSION
-dontwarn com.huawei.android.telephony.ServiceStateEx
-dontwarn com.huawei.appgallery.log.LogAdaptor
-dontwarn com.huawei.hms.commonkit.config.Config
-dontwarn com.huawei.hms.framework.network.restclient.dnkeeper.DNKeeperManager
-dontwarn com.huawei.hms.framework.network.restclient.dnkeeper.RequestHost
-dontwarn com.huawei.hms.framework.network.restclient.hwhttp.ClientConfiguration
-dontwarn com.huawei.hms.framework.network.restclient.hwhttp.dns.DnsResult
-dontwarn com.huawei.hms.hquic.HQUICException
-dontwarn com.huawei.hms.hquic.HQUICManager$HQUICInitCallback
-dontwarn com.huawei.hms.hquic.HQUICManager
-dontwarn com.huawei.hms.hquic.HQUICProvider
-dontwarn com.huawei.hms.iapfull.IIapFullAPI
-dontwarn com.huawei.hms.iapfull.IIapFullAPIVer4
-dontwarn com.huawei.hms.iapfull.IapFullAPIFactory
-dontwarn com.huawei.hms.iapfull.bean.PayRequest
-dontwarn com.huawei.hms.iapfull.bean.WebConsumeOwnedPurchaseRequest
-dontwarn com.huawei.hms.iapfull.bean.WebIsEnvReadyRequest
-dontwarn com.huawei.hms.iapfull.bean.WebOrderRequest
-dontwarn com.huawei.hms.iapfull.bean.WebOwnedPurchasesRequest
-dontwarn com.huawei.hms.iapfull.bean.WebProductDetailRequest
-dontwarn com.huawei.hms.iapfull.bean.WebProductInfoRequest
-dontwarn com.huawei.hms.iapfull.bean.WebProductPayRequest
-dontwarn com.huawei.hms.iapfull.bean.WebPurchaseInfoRequest
-dontwarn com.huawei.hms.iapfull.webpay.callback.WebPayCallback
-dontwarn com.huawei.hms.kit.awareness.Awareness
-dontwarn com.huawei.hms.kit.awareness.DonateClient
-dontwarn com.huawei.hms.kit.awareness.donate.DonateResponse
-dontwarn com.huawei.hms.kit.awareness.donate.message.InsightIntent
-dontwarn com.huawei.hms.kit.awareness.status.DonateStatus
-dontwarn com.huawei.hms.maps.UserRegionUnknownException
-dontwarn com.huawei.hms.network.AdvanceNetworkKitProvider
-dontwarn com.huawei.hms.network.abtest.ABHelper
-dontwarn com.huawei.hms.network.api.advance.AdvanceNetworkKit
-dontwarn com.huawei.hms.network.api.advance.BandwidthCallBack
-dontwarn com.huawei.hms.network.api.advance.ReportCallBack
-dontwarn com.huawei.hms.network.api.advance.WrapperLogger
-dontwarn com.huawei.hms.network.httpclient.hianalytics.EditableMetrics
-dontwarn com.huawei.hms.support.account.request.AccountAuthParams
-dontwarn com.huawei.hms.support.hwid.result.AuthHuaweiId
-dontwarn com.huawei.libcore.io.ExternalStorageFile
-dontwarn com.huawei.libcore.io.ExternalStorageFileInputStream
-dontwarn com.huawei.libcore.io.ExternalStorageFileOutputStream
-dontwarn com.huawei.libcore.io.ExternalStorageRandomAccessFile
-dontwarn org.chromium.net.BidirectionalStream$Callback
-dontwarn org.chromium.net.BidirectionalStream
-dontwarn org.chromium.net.CronetEngine
-dontwarn org.chromium.net.CronetException
-dontwarn org.chromium.net.ExperimentalBidirectionalStream$Builder
-dontwarn org.chromium.net.ExperimentalBidirectionalStream
-dontwarn org.chromium.net.ExperimentalCronetEngine$Builder
-dontwarn org.chromium.net.ExperimentalCronetEngine
-dontwarn org.chromium.net.ExperimentalUrlRequest$Builder
-dontwarn org.chromium.net.ExperimentalUrlRequest
-dontwarn org.chromium.net.NetworkException
-dontwarn org.chromium.net.NetworkQualityRttListener
-dontwarn org.chromium.net.RequestFinishedInfo$Listener
-dontwarn org.chromium.net.RequestFinishedInfo$Metrics
-dontwarn org.chromium.net.RequestFinishedInfo
-dontwarn org.chromium.net.UploadDataProvider
-dontwarn org.chromium.net.UploadDataSink
-dontwarn org.chromium.net.UrlRequest$Builder
-dontwarn org.chromium.net.UrlRequest$Callback
-dontwarn org.chromium.net.UrlRequest
-dontwarn org.chromium.net.UrlResponseInfo
-dontwarn org.chromium.net.impl.ImplVersion

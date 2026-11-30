package org.loxsols.net.service.dns.loulandns.client.subway.impl.ssh;


import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.net.DatagramPacket;
import java.net.Socket;

import java.nio.ByteBuffer;
import java.util.HashMap;

import org.loxsols.net.service.dns.loulandns.client.*;
import org.loxsols.net.service.dns.loulandns.client.impl.simple.*;
import org.loxsols.net.service.dns.loulandns.client.common.DNSClientCommonException;
import org.loxsols.net.service.dns.loulandns.client.common.LoulanDNSClientConstants;
import org.loxsols.net.service.dns.loulandns.server.logical.model.protocol.dns.factory.impl.message.SimpleDNSMessageFactoryImpl;
import org.loxsols.net.service.dns.loulandns.server.logical.model.protocol.dns.factory.message.*;
import org.loxsols.net.service.dns.loulandns.server.logical.model.protocol.dns.factory.model.*;
import org.loxsols.net.service.dns.loulandns.server.logical.model.protocol.dns.message.IDNSMessage;
import org.loxsols.net.service.dns.loulandns.server.logical.model.protocol.dns.message.IDNSQuestionMessage;
import org.loxsols.net.service.dns.loulandns.server.logical.model.protocol.dns.message.IDNSResponseMessage;
import org.loxsols.net.service.dns.loulandns.server.logical.model.protocol.dns.message.section.IDNSHeaderSection;
import org.loxsols.net.service.dns.loulandns.server.logical.model.protocol.dns.message.section.IDNSResourceRecord;
import org.loxsols.net.service.dns.loulandns.server.logical.service.dns.resolver.IDNSResolverInstance;
import org.loxsols.net.service.dns.loulandns.server.logical.service.dns.resolver.impl.outbound.TCPResolverInstanceImpl;
import org.loxsols.net.service.dns.loulandns.server.logical.service.dns.resolver.impl.outbound.UDPResolverInstanceImpl;
import org.loxsols.net.service.dns.loulandns.server.logical.service.dns.resolver.IDNSResolverInstance;
import org.loxsols.net.service.dns.loulandns.server.common.*;
import org.loxsols.net.service.dns.loulandns.server.common.constants.DNSProtocolConstants;
import org.loxsols.net.service.dns.loulandns.server.common.constants.LoulanDNSConstants;
import org.loxsols.net.service.dns.loulandns.server.common.util.LoulanDNSCommonUtils;
import org.loxsols.net.service.dns.loulandns.server.common.util.LoulanDNSDebugUtils;
import org.loxsols.net.service.dns.loulandns.server.common.util.LoulanDNSProtocolUtils;
import org.loxsols.net.service.dns.loulandns.client.subway.*;
import org.loxsols.net.service.dns.loulandns.client.subway.common.DNSSubwayCommonException;
import org.loxsols.net.service.dns.loulandns.client.subway.common.DNSSubwayConstants;
import org.loxsols.net.service.dns.loulandns.client.subway.common.DNSSubwayUtils;
import org.loxsols.net.service.dns.loulandns.client.subway.common.exception.DNSResponseErrorException;
import org.loxsols.net.service.dns.loulandns.client.subway.impl.ssh.module.SSHSessionInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.*;


import org.apache.sshd.client.SshClient;
import org.apache.sshd.client.session.ClientSession;
import org.apache.sshd.common.io.IoWriteFuture;
import org.apache.sshd.common.util.buffer.ByteArrayBuffer;
import org.apache.sshd.common.util.net.SshdSocketAddress;
import org.apache.sshd.core.CoreModuleProperties;


import sockslib.client.SocksProxy;
import sockslib.client.SocksSocket;
import sockslib.client.CommandReplyMessage;
import sockslib.client.Socks5;
import sockslib.client.Socks5DatagramSocket;
import sockslib.common.UsernamePasswordCredentials;

import java.util.concurrent.TimeUnit;
import java.util.Properties;
import java.util.List;
import java.util.ArrayList;

public class SSHGatewayImpl implements IDNSSubwayGateway
{

    SSHSessionInstance sshSessionInstance;
    List<SSHTunnelInstance> sshTunnelInstanceList = new ArrayList<SSHTunnelInstance>();

    LoulanDNSProtocolUtils protocolUtils = new LoulanDNSProtocolUtils();
    LoulanDNSCommonUtils commonUtils = new LoulanDNSCommonUtils();

    // コンストラクタ.
    public SSHGatewayImpl(SSHSessionInstance sshSessionInstance, IDNSResolverInstance subResolverInstance) throws DNSSubwayCommonException
    {
        setSSHSessionInstance(sshSessionInstance);
        setSubResolverInstance(subResolverInstance);
    }


    public void setSSHSessionInstance(SSHSessionInstance instance)
    {
        this.sshSessionInstance = instance;
    }

    public SSHSessionInstance getSSHSessionInstance()
    {
        return sshSessionInstance;
    }

    public List<SSHTunnelInstance> getSSHTunnelInstanceList()
    {
        return sshTunnelInstanceList;
    }

    public void addSSHTunnelInstance(SSHTunnelInstance instance)
    {
        List<SSHTunnelInstance> list = getSSHTunnelInstanceList();
        list.add( instance );
    }





    private String localAddress;

    private String targetHost;
    private int[] targetPortList;


    // 実際にbindして使用しているローカルのIPアドレス
    private String localBindAddress;


    // サブリゾルバモード
    private String subResolverMode;


    // サブリゾルバ
    private IDNSResolverInstance subResolverInstance;
    

    DNSSubwayUtils dnsSubwayUtils = new DNSSubwayUtils();


    public String getSSHServerHost() throws DNSSubwayCommonException
    {
        String sshServerHost = getSSHSessionInstance().getSSHServerHost();
        return sshServerHost;
    }


    public int getSSHServerPort() throws DNSSubwayCommonException
    {
        int sshServerPort = getSSHSessionInstance().getSSHServerPort();
        return sshServerPort;
    }


    public String getSSHUser() throws DNSSubwayCommonException
    {
        String sshUser = getSSHSessionInstance().getSSHUser();
        return sshUser;
    }
    
    public String getSSHPassword() throws DNSSubwayCommonException
    {
        String sshPassword = getSSHSessionInstance().getSSHPassword();
        return sshPassword;
    }


    public String getLocalAddress() throws DNSSubwayCommonException
    {
        return localAddress;
    }

    public void setLocalAddress(String value) throws DNSSubwayCommonException
    {
        this.localAddress = value;
    }


    public String getTargetHost() throws DNSSubwayCommonException
    {
        return this.targetHost;
    }

    public void setTargetHost(String value) throws DNSSubwayCommonException
    {
        this.targetHost = value;
    }

    public int[] getTargetPortList() throws DNSSubwayCommonException
    {
        return this.targetPortList;
    }

    public void setTargetPortList(int[] list) throws DNSSubwayCommonException
    {
        this.targetPortList = list;
    }


    // ターゲットホストのポート番号のリストを文字列(","区切りテキスト)で指定する.
    public void setTargetPortList(String listString) throws DNSSubwayCommonException
    {
        int[] portList = dnsSubwayUtils.getPortListFromString(listString);
        setTargetPortList(portList);
    }

    
    // ポート転送するTCPポート番号のリストを取得する.
    public int[] getForwardTCPPortList() throws DNSSubwayCommonException
    {
        // TCPポート転送するポート番号のリストは、ターゲットホストのポート番号のリストをそのまま転用する.
        int[] forwardPortList = getTargetPortList().clone();
        return forwardPortList;
    }

    // ポート転送するTCPポート番号のリストを文字列で取得する.
    public String getForwardTCPPortListString() throws DNSSubwayCommonException
    {
        int[] portList = getForwardTCPPortList();
        String portListString = dnsSubwayUtils.getPortListString(portList);
        return portListString;
    }


    public void setLocalBindAddress(String address)
    {
        this.localBindAddress = address;
    }

    public String getLocalBindAddress()
    {
        return this.localBindAddress;
    }

    
    public void setSubResoverMode(String mode)
    {
        this.subResolverMode = mode;
    }

    public String getSubResolverMode()
    {
        return this.subResolverMode;
    }


    public void setSubResolverInstance(IDNSResolverInstance instance)
    {
        this.subResolverInstance = instance;
    }

    public IDNSResolverInstance getSubResolverInstance()
    {
        return this.subResolverInstance;
    }



    public void init(Properties properties) throws DNSSubwayCommonException
    {


        // ------ SSHトンネルの入り口のI/Fの設定処理.
        // ローカルアドレス
        String localAddress = properties.getProperty( DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_LOCAL_ADDRESS );
        if ( localAddress == null || localAddress.isEmpty() )
        {
            String msg = String.format("Failed to init SSHGateway. LocalAddress is not specified. key=%s", DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_LOCAL_ADDRESS );
            DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
            throw exception;
        }
        setLocalAddress(localAddress);

        // 2026/08/20 ローカルポートの設定処理はコメントアウトする.ターゲットホストのポート番号のリストをそのままフォワードポートとする.
        // // ローカルポート
        // String localPortString = properties.getProperty( DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_LOCAL_PORT );
        // if ( localPortString == null || localPortString.isEmpty() )
        // {
        //     String msg = String.format("Failed to init SSHGateway. LocalPort is not specified. key=%s", DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_LOCAL_PORT );
        //     DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
        //     throw exception;
        // }

        // try
        // {
        //     int localPort = Integer.parseInt(localPortString);
        //     setLocalPort(localPort);
        // }
        // catch(NumberFormatException cause)
        // {
        //     String msg = String.format("Failed to init SSHGateway, caused by Invalid local port value. key=%s, value=%s", DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_LOCAL_PORT, localPortString );
        //     DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
        //     throw exception;
        // }

        // ----------


        // ------ SSHトンネルの出口のI/Fの設定処理.
        // ターゲットホスト (SSHトンネルの出口の先の向き先)
        String targetHost = properties.getProperty( DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_TARGET_HOST );
        if ( targetHost == null || targetHost.isEmpty() )
        {
            String msg = String.format("Failed to init SSHGateway. TargetHost is not specified. key=%s", DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_TARGET_HOST );
            DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
            throw exception;
        }
        setTargetHost(targetHost);


        // ターゲットポート (SSHトンネルの出口の先の向き先)
        String targetPortListString = properties.getProperty( DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_TARGET_PORT );
        if ( targetPortListString == null || targetPortListString.isEmpty() )
        {
            String msg = String.format("Failed to init SSHGateway. TargetPort is not specified. key=%s", DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_TARGET_PORT );
            DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
            throw exception;
        }
        // -------

        try
        {
            setTargetPortList(targetPortListString);
        }
        catch(DNSSubwayCommonException cause)
        {
            String msg = String.format("Failed to init SSHGateway, caused by Invalid target port value. key=%s, value=%s", DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_TARGET_PORT, targetPortListString );
            DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
            throw exception;
        }


        // サブリゾルバの動作モード(DNS-Subwayの接続先リモートホストの名前解決処理のモード)を取得
        String subResolverMode = properties.getProperty( DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_SUB_RESOLVER_MODE );
        if ( subResolverMode == null || subResolverMode.isEmpty() )
        {
            String msg = String.format("Failed to init SSHGateway. SubResolveMode is not specified. key=%s", DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_SUB_RESOLVER_MODE );
            DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
            throw exception;
        }
        this.setSubResoverMode(subResolverMode);


    }

    public void open() throws DNSSubwayCommonException
    {
        SSHSessionInstance sshSessionInstance = getSSHSessionInstance();
        if ( sshSessionInstance == null )
        {
            String msg = String.format("Failed to open SSH Gateway. SSH session instance is null.");
            DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
            throw exception; 
        }


        synchronized(sshSessionInstance)
        {
            if ( sshSessionInstance.isOpen() == false )
            {
                // SSHセッションがまだオープン済みでないのでオープンする.
                sshSessionInstance.open();
            }
        }


        String remoteHostAddress;
        IDNSResponseMessage responseMessage = null;

        // TODO : サブリゾルバの問い合わせ時に同期すべきか検討
        //// synchronized(sshSessionInstance)
        {
            // トンネルの接続先たるリモートホストの名前解決処理.
            String remoteHost = getTargetHost();
            String subResolverMode = getSubResolverMode();
            if ( subResolverMode.equals(DNSSubwayConstants.COSNT_DNS_SUBWAY_SUB_RESOLVER_MODE_LOCAL) )
            {
                // リモートホストの名前解決をlocal(本システム内のサブリゾルバ)で実行する.
                IDNSResolverInstance subResolverInstance = getSubResolverInstance();

                try
                {
                    IDNSMessageFactory messageFactory = new SimpleDNSMessageFactoryImpl();
                    IDNSQuestionMessage questionMessage = messageFactory.createQuestionDNSMesssage(remoteHost, DNSProtocolConstants.DNS_RR_TYPE_A, DNSProtocolConstants.DNS_CLASS_IN);

                    IDNSHeaderSection headerSection = questionMessage.getDNSHeaderSection();
                    headerSection.setOPCode(0);
                    headerSection.setQR(0);
                    headerSection.setRD(1);
                    headerSection.setQDCOUNT(1);

                    responseMessage = subResolverInstance.resolve(questionMessage);

                }
                catch(DNSServiceCommonException cause)
                {
                    String msg = String.format("Failed to open SSH Gateway, caused by failed to resolve RemoteHostAddress by SubResolver on local. RemoteHost=%s, SubResolverMode=%s, SubResolverInstance=%s", remoteHost, subResolverMode, subResolverInstance.toString() );
                    DNSSubwayCommonException exception = new DNSSubwayCommonException(msg, cause);
                    throw exception; 
                }


            }
            else if ( subResolverMode.equals(DNSSubwayConstants.COSNT_DNS_SUBWAY_SUB_RESOLVER_MODE_FORWARD) )
            {
                // リモートホストの名前解決をフォワード問い合わせする.

                // DNSの問い合わせ経路用にSSHトンネル(ローカルポートフォワード)を張る.
                // このSSHトンネルを経由して、DNS問い合わせを踏み台サーバー経由でフォワードする.
                // 当然、UDP問い合わせは使用できないので、TCP#53/DoT/DoHのようなTCPベースの問い合わせをすることになる.
                // 
                // NOTE :   当初はSOCKS I/F(SSHのダイナミックポートフォワード)を使用しようと試みたが、以下の理由で断念した.
                //          ApacheMinaのダイナミックポートフォワードはUDPアソシエートには対応していない.
                //          このため、現状ではUDP#53のDNSクエリは転送できない.
                // 
                // TODO :   将来的に、UDPアソシエートに対応したSOCKSサーバー経由のフォワード問い合わせを検討する.


                // DNSクエリを中継するSSHトンネルのGWを設定.
                String localDNSGWAddress = "127.0.0.1";     // TODO : とりあえず、127.0.0.1に固定する.
                int localDNSGWPort = 0;                     // SSHトンネルの構築時に動的にポートを設定する.

                // DNSクエリをフォワードする先のDNSサーバーを設定.
                String forwardDNSSVAddress = "1.1.1.1";  // TODO : とりあえず、Cloudflareに設定する.
                int forwardDNSSVPort = 53;               // TDOO : とりあえず、TCP#53(非暗号化)に設定する.
                
                try
                {
                    // DNSクエリを中継するSSHトンネルのGWを設定.
                    SshdSocketAddress localDNSGWSocket = new SshdSocketAddress(localDNSGWAddress, localDNSGWPort );

                    // DNSクエリをフォワードする先のDNSサーバーを設定.
                    SshdSocketAddress forwardDNSSVSocket = new SshdSocketAddress(forwardDNSSVAddress, forwardDNSSVPort );

                    // ローカルポートフォワードを開始.
                    localDNSGWSocket = sshSessionInstance.getSSHSession().startLocalPortForwarding(localDNSGWSocket, forwardDNSSVSocket);

                    // 実際にbindしたアドレスとポート番号を取得.
                    localDNSGWAddress = commonUtils.toIPAddressString( localDNSGWSocket.getFirstExternalNetwork4Address() );
                    localDNSGWPort = localDNSGWSocket.getPort();

                }
                catch(IOException cause)
                {
                    String msg = String.format("Failed to open SSH Gateway, caused by failed to start SSH LocalPortForwarding(SOCKS I/F) service on local. RemoteHost=%s, SubResolverMode=%s, SubResolverInstance=%s", remoteHost, subResolverMode, subResolverInstance.toString() );
                    DNSSubwayCommonException exception = new DNSSubwayCommonException(msg, cause);
                    throw exception; 
                }
                catch(DNSServiceCommonException cause)
                {
                    String msg = String.format("Failed to open SSH Gateway, caused by failed to start SSH LocalPortForwarding(SOCKS I/F) service on local. RemoteHost=%s, SubResolverMode=%s, SubResolverInstance=%s", remoteHost, subResolverMode, subResolverInstance.toString() );
                    DNSSubwayCommonException exception = new DNSSubwayCommonException(msg, cause);
                    throw exception;
                }


                // TCP#53 DNS問い合わせ
                try 
                {
                    // Socket socket = new Socket(localDNSGWAddress, localDNSGWPort);
                    Socket socket = new Socket("127.0.0.1", localDNSGWPort);

                    OutputStream outputStream = socket.getOutputStream();
                    InputStream inputStream = socket.getInputStream();

                    // ----------------------------
                    // 以下、TCP#53リゾルバをSSHトンネル経由で実行
                    // ----------------------------
                    IDNSMessageFactory messageFactory = new SimpleDNSMessageFactoryImpl();
                    IDNSQuestionMessage questionMessage = messageFactory.createQuestionDNSMesssage(remoteHost, DNSProtocolConstants.DNS_RR_TYPE_A, DNSProtocolConstants.DNS_CLASS_IN);

                    IDNSHeaderSection headerSection = questionMessage.getDNSHeaderSection();
                    headerSection.setOPCode(0);
                    headerSection.setQR(0);
                    headerSection.setRD(1);
                    headerSection.setQDCOUNT(1);

                    // --- 送信パケットの作成 ---
                    byte[] wiredDNSMessage = questionMessage.getDNSMessageBytes();
                    byte[] sendHeader = protocolUtils.int16ToBytes(wiredDNSMessage.length);

                    // --- DNSクエリの送信
                    outputStream.write(sendHeader);
                    outputStream.write(wiredDNSMessage);

                    // DNSレスポンスの受信
                    byte[] recvHeader = inputStream.readNBytes(2);
                    int recvPacketSize = (int)protocolUtils.bytesToUInt16(recvHeader);
                    byte[] wiredRecvDNSMessage = inputStream.readNBytes(recvPacketSize);

                    socket.close();

                    responseMessage = messageFactory.createResponseDNSMesssage(wiredRecvDNSMessage);
                    
                    System.out.println("[DEBUG] DNSレスポンス内容: " + responseMessage);

                }
                catch (IOException cause)
                {
                    String msg = String.format("Failed to handle forward DNS query, caused by IOException. localDNSGWAddress=%s, localDNSGWPort=%d", localDNSGWAddress, localDNSGWPort );
                    DNSSubwayCommonException exception = new DNSSubwayCommonException(msg, cause);
                    throw exception; 
                }
                catch(DNSServiceCommonException cause)
                {
                    String msg = String.format("Failed to handle forward DNS query, caused by DNSServiceCommonException.");
                    DNSSubwayCommonException exception = new DNSSubwayCommonException(msg, cause);
                    throw exception; 
                }




            }
            else
            {
                // 未定義のサブリゾルバ動作モードが指定された.
                String msg = String.format("Failed to open SSH Gateway. Invalid SubResovlerMode : %s", subResolverMode );
                DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
                throw exception; 
            }


            // DNSレスポンスのチェック処理
            try
            {

                if ( responseMessage == null )
                {
                    // DNSレスポンスメッセージが返ってきていない.
                    //  -> 例外をスローする.
                    String msg = String.format("Failed to open SSH Gateway, caused by failed to resolve RemoteHostAddress by SubResolver on local. The Resolver returuned null. RemoteHost=%s, SubResolverMode=%s, SubResolverInstance=%s", remoteHost, subResolverMode, subResolverInstance.toString() );
                    DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
                    throw exception; 
                }

                long rCode = responseMessage.getDNSHeaderSection().getRCode();
                if ( rCode != DNSProtocolConstants.DNS_RCODE_NOERROR )
                {
                    // DNSレスポンスコードが異常(NOERRORでない)の場合は、例外をスローする.
                    String debugString = protocolUtils.toDNSDebugMessage( responseMessage.getDNSMessageBytes() );
                    LoulanDNSDebugUtils.printDebug(getClass(), "open() : DNSResponse", debugString );

                    String msg = String.format("Failed to open SSH Gateway, caused by failed to resolve RemoteHostAddress by SubResolver on local. The DNS Repsonse Code is NOT NOERROR. RemoteHost=%s, SubResolverMode=%s, SubResolverInstance=%s, DNSResponseCode=%s DNSResponse=%s", remoteHost, subResolverMode, subResolverInstance.toString(), responseMessage.getDNSHeaderSection().getRCodeString(), debugString );
                    
                    // 2026/11/13 : DNSレスポンスコードがNOERROR以外の場合は、DNSResponseErrorExceptionをスローするように修正.
                    DNSResponseErrorException exception = new DNSResponseErrorException(msg, responseMessage);
                    throw exception;
                }


                if ( responseMessage.getDNSHeaderSection().getANCOUNT() == 0 || responseMessage.getDNSAnswerSection().getDNSRRCount() == 0 )
                {
                    // DNSレスポンスコードが正常なのに、DNSレスポンスメッセージの回答セクションが空.
                    // 　-> 例外をスローする.

                    String debugString = protocolUtils.toDNSDebugMessage( responseMessage.getDNSMessageBytes() );
                    LoulanDNSDebugUtils.printDebug(getClass(), "open() : DNSResponse", debugString );

                    String msg = String.format("Failed to open SSH Gateway, caused by failed to resolve RemoteHostAddress by SubResolver on local. The DNS Repsonse has NO ANCOUNT. RemoteHost=%s, SubResolverMode=%s, SubResolverInstance=%s, DNSResponseCode=%s, DNSResponse=%s", remoteHost, subResolverMode, subResolverInstance.toString(), responseMessage.getDNSHeaderSection().getRCodeString(), debugString );
                    DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
                
                    // For DEBUG
                    // DNSレスポンスコードが正常なのに、DNSレスポンスメッセージの回答セクションが空なのはかなり異常なので例外を標準出力する.
                    exception.printStackTrace();

                    throw exception; 
                }

            }
            catch(DNSServiceCommonException cause)
            {
                String msg = String.format("Failed to open SSH Gateway, caused by failed to resolve RemoteHostAddress by SubResolver on local. The DNS Repsonse has NO ANCOUNT. RemoteHost=%s, SubResolverMode=%s, SubResolverInstance=%s, DNSResponse=%s", remoteHost, subResolverMode, subResolverInstance.toString(), responseMessage.toString() );
                DNSSubwayCommonException exception = new DNSSubwayCommonException(msg, cause);
                throw exception; 
            }

            try
            {


                    InetAddress inetAddress = null;
                    int rrTTL = 0;
                    for( IDNSResourceRecord rr : responseMessage.getDNSAnswerSection().getDNSResourceRecords() )
                    {
                        byte[] addressBytes = rr.getResourceRData();
                        rrTTL = rr.getResourceTTL();
                        if ( rr.getResourceType() == DNSProtocolConstants.DNS_RR_TYPE_A )
                        {
                            inetAddress = protocolUtils.rdataToIPv4Address(addressBytes);
                        }
                        else if ( rr.getResourceType() == DNSProtocolConstants.DNS_RR_TYPE_AAAA )
                        {
                            inetAddress = protocolUtils.rdataToIPv6Address(addressBytes);
                        }
                        else
                        {
                            // RRタイプがAまたはAAAAでないリソースレコードは読み飛ばす.
                            continue;
                        }
                    }

                    if ( inetAddress == null )
                    {
                        String debugString = protocolUtils.toDNSDebugMessage( responseMessage.getDNSMessageBytes() );
                        LoulanDNSDebugUtils.printDebug(getClass(), "open() : DNSResponse", debugString );

                        String msg = String.format("Failed to open SSH Gateway, caused by failed to resolve RemoteHostAddress by SubResolver on local. The DNS Repsonse has NO A/AAAA RR. RemoteHost=%s, SubResolverMode=%s, SubResolverInstance=%s, DNSResponse=%s", remoteHost, subResolverMode, subResolverInstance.toString(), debugString );
                        DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
                        throw exception; 
                    }

                    remoteHostAddress = protocolUtils.inetAddressToIPAddressString(inetAddress);
                }
                catch(DNSServiceCommonException cause)
                {
                    String msg = String.format("Failed to open SSH Gateway, caused by failed to resolve RemoteHostAddress by SubResolver on local. RemoteHost=%s, SubResolverMode=%s, SubResolverInstance=%s", remoteHost, subResolverMode, subResolverInstance.toString() );
                    DNSSubwayCommonException exception = new DNSSubwayCommonException(msg, cause);
                    throw exception; 
                }

        }


        // 2026/09/14 同期処理を追加.
        // ローカル環境でbind可能なIP/ポート番号を並列に取得して競合が起きていたため.
        // TDOO : 将来的には、性能面でこの同期処理部分を改善する必要があるだろう. 
        synchronized(sshSessionInstance)
        {



            // GWの入り口アドレス(ローカルIPアドレス)はサブネット指定された文字列(Ex. 127.0.0.0/24)などから実際のアドレス文字列(Ex. 127.0.0.128)を生成して使用する.
            String localBindAddress = getEnableLocalSocketAddress();
            setLocalBindAddress(localBindAddress);

            // Apache MINAのSSHセッションは、単一のセッション内で複数のSSHトンネルを構築できる.
            for( int forwardPort : getForwardTCPPortList() )
            {
                // ローカルポートもリモートポートもフォワードするポート番号のリストをそのまま使用する.
                // (G/Wの入り口のポート番号と出口のそれが一致するようにする.)
                    
                int localBindPort = forwardPort;

                int remotePort = forwardPort;
                SSHTunnelInstance sshTunnelInstance = new SSHTunnelInstance( sshSessionInstance, localBindAddress, localBindPort, remoteHostAddress, remotePort  );
                
                // SSHトンネルを構築する.
                // ローカルポートフォワーディングの開始（入り口の構築）
                // ローカルの localPort への通信が、SSH先を経由して targetHost:targetPort へ転送される
                sshTunnelInstance.open();

                addSSHTunnelInstance(sshTunnelInstance);
            }
        }

    }

    
    public void close() throws DNSSubwayCommonException
    {

        for( SSHTunnelInstance instance : getSSHTunnelInstanceList() )
        {
            // SSHトンネル(ローカルポートフォワード)を全て閉塞する.
            instance.close();
        }


        // SSHセッションもクローズする.
        SSHSessionInstance sshSessionInstance = getSSHSessionInstance();
        sshSessionInstance.close();
    }

    public int write(byte[] bytes) throws DNSSubwayCommonException
    {
        // 一応、SSHセッションに強引に横から書き込む機能を実装する.
        // SSHトンネルなので、本来はTCPでローカルポートに接続して書き込んでもらうのが正しい.

        String msg = String.format("Not Implemented.");
        DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
        throw exception;
    }


    public byte[] read(int size) throws DNSSubwayCommonException
    {
        // 未実装 : そもそもSSHトンネルなので、パケットを横取りすると意味がない.
        String msg = String.format("Not Implemented.");
        DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
        throw exception;
    }



    /**
     * 実際にbindしているGWの入り口IPアドレスを返す.
     * 
     */
    public String getGatewayAddress() throws DNSSubwayCommonException
    {
        String gwAddress = getLocalBindAddress();
        if ( gwAddress == null || gwAddress.isEmpty() )
        {
            String msg = String.format("Failed to get G/W Address. The local bind address is not set. target-host=%s, target-port=%s", getTargetHost(), dnsSubwayUtils.getPortListString( getTargetPortList() ) );
            DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
            throw exception;
        }
        
        return gwAddress;
    }


    /**
     * GWがポート転送している(またはこれからする)ポート番号のリストを返す.
     * 
     */
    public int[] getGatewayPortList() throws DNSSubwayCommonException
    {
         int[] gwPortList = getForwardTCPPortList();
         return gwPortList;
    }


    /**
     * 指定されたIPアドレス(サブネットワーク形式:"xxx.xxx.xxx.xxx/yy")とポート番号の組み合わせから、使用可能なローカルのIPアドレス文字列を返す.
     * 
     * @return
     * @throws DNSSubwayCommonException
     */
    protected String getEnableLocalSocketAddress() throws DNSSubwayCommonException
    {
        String localAddress = getLocalAddress();
        int[] portList = getForwardTCPPortList();

        String enableIPAddressString = null;

        if ( dnsSubwayUtils.isIPSubnetFormatString(localAddress) )
        {
            // サブネットワーク形式("xxx.xxx.xxx.xxx/yy")なので、候補アドレスの一覧からbind可能なアドレスを探す.
            // List<String> addressList = dnsSubwayUtils.getIPAddressListFromIPSubnetFormat(localAddress);
            // for( String addr : addressList )
            // {
            //     int[] portList = getForwardTCPPortList();
            //     if ( dnsSubwayUtils.isEnableToBindTCPAddress(addr, portList) )
            //     {
            //         ipAddressString = addr;
            //         break;
            //     }
            // }

            // アドレス空間中の最小アドレス値を取得する. Ex.) "127.0.0.0/8" -> 127.0.0.1
            String lowAddressString = dnsSubwayUtils.getIPAddressSpaceLowAddressFromIPSubnetFormat(localAddress);
            long lowAddressValue = dnsSubwayUtils.getIPv4AddressLongValue(lowAddressString);

            // アドレス空間中のアドレス個数を取得する. Ex.)"127.0.0.0/8" -> (2^24 - 2)個. ネットワークアドレスとブロードキャストアドレスは除く.
            long size = dnsSubwayUtils.getIPAddressSpaceSizeFromIPSubnetFormat(localAddress);

            // 2026/09/14 追加. 
            // 便宜上、アドレス空間中で使用する最小インデックスを設定する.
            // 127.0.0.1で頻繁に他プロセスが使用するアドレスとの衝突が発生するため、インデックスを100に設定する.
            // 即ち、127.0.0.100からbindするようにする.
            long addressIndexStart = 100;

            // 指定されたアドレス空間からbind可能なI/Fを取得する.
            for(long i=addressIndexStart; i < size; i++)
            {
                long addressValue = lowAddressValue + i;
                InetAddress address = dnsSubwayUtils.getIPv4AddressFromLongValue(addressValue);

                if ( dnsSubwayUtils.isEnableToBindTCPAddress(address, portList) )
                {
                    LoulanDNSProtocolUtils protocolUtils = new LoulanDNSProtocolUtils();
                    try
                    {
                        enableIPAddressString = protocolUtils.inetAddressToIPAddressString(address);
                    }
                    catch(DNSServiceCommonException cause)
                    {
                        String msg = String.format("Failed to check Enable local socket address. localAddress=%s", localAddress);
                        DNSSubwayCommonException exception = new DNSSubwayCommonException(msg, cause);
                        throw exception;
                    }

                    break;
                }
            }
        }
        else
        {
            if ( dnsSubwayUtils.isEnableToBindTCPAddress(localAddress, portList)  )
            {
                enableIPAddressString = localAddress;
            }
        }

        if ( enableIPAddressString == null )
        {
            // bindできそうなアドレスが存在しなかった.
            String msg = String.format("Failed to bind SocketAddress. localAddress=%s, forwardPortList=%s", localAddress, getForwardTCPPortListString());
            DNSSubwayCommonException exception = new DNSSubwayCommonException(msg);
            throw exception;
        }

        return enableIPAddressString;
    }




    /**
     * SSHトンネルを管理するためのインスタンスクラス.(インナークラス).
     * 
     * SSHTunnelInstance
     */
    class SSHTunnelInstance
    {

        SSHSessionInstance sshSessionInstance;

        String localAddress;
        int localPort;

        String remoteAddress;
        int remotePort;

        SshdSocketAddress localSSHSocketAddress;
        SshdSocketAddress remoteSSHSocketAddress;


        public void setSSHSessionInstance(SSHSessionInstance instance)
        {
            this.sshSessionInstance = instance;
        }

        public SSHSessionInstance getSSHSessionInstance()
        {
            return this.sshSessionInstance;
        }

        public void setLocalAddress(String value)
        {
            this.localAddress = value;
        }

        public String getLocalAddress()
        {
            return this.localAddress;
        }

        public void setLocalPort(int value)
        {
            this.localPort = value;
        }

        public int getLocalPort()
        {
            return this.localPort;
        }

        public void setRemoteAddress(String value)
        {
            this.remoteAddress = value;
        }

        public String getRemoteAddress()
        {
            return this.remoteAddress;
        }

        public void setRemotePort(int value)
        {
            this.remotePort = value;
        }

        public int getRemotePort()
        {
            return this.remotePort;
        }


        public InetSocketAddress getLocalSocketAddress()
        {
            InetSocketAddress localSocketAddress = new InetSocketAddress( this.getLocalAddress(), this.getLocalPort() );
            return localSocketAddress;
        }

        public InetSocketAddress getRemoteSocketAddress()
        {
            InetSocketAddress remoteSocketAddress = new InetSocketAddress( this.getRemoteAddress(), this.getRemotePort() );
            return remoteSocketAddress;
        }

        public SshdSocketAddress getLocalSSHSocketAddress()
        {
            InetSocketAddress localSocketAddress = getLocalSocketAddress();
            SshdSocketAddress localSSHSocketAddress = new SshdSocketAddress(localSocketAddress);
            return localSSHSocketAddress;
        }

        public SshdSocketAddress getRemoteSSHSocketAddress()
        {
            InetSocketAddress remoteSocketAddress = getRemoteSocketAddress();
            SshdSocketAddress remoteSSHSocketAddress = new SshdSocketAddress(remoteSocketAddress);
            return remoteSSHSocketAddress;
        }

        public void init(SSHSessionInstance sshSessionInstance, String localAddress, int localPort, String remoteAddress, int remotePort )
        {
            this.setSSHSessionInstance(sshSessionInstance);

            this.setLocalAddress(localAddress);
            this.setLocalPort(localPort);
            
            this.setRemoteAddress(remoteAddress);
            this.setRemotePort(remotePort);
        }

        public SSHTunnelInstance(SSHSessionInstance sshSessionInstance, String localAddress, int localPort, String remoteAddress, int remotePort )
        {
            init(sshSessionInstance, localAddress, localPort, remoteAddress, remotePort);
        }


        /**
         * SSHトンネル(ローカルポートフォワード)を開通する.
         * 
         * @throws DNSSubwayCommonException
         */
        public void open() throws DNSSubwayCommonException
        {
            SSHSessionInstance sshSessionInstance = getSSHSessionInstance();
            sshSessionInstance.startLocalPortForwarding(getLocalSocketAddress(), getRemoteSocketAddress());
        }


        /**
         * SSHトンネル(ローカルポートフォワード)を閉塞する.
         * 
         * @return
         * @throws DNSSubwayCommonException
         */
        public void close() throws DNSSubwayCommonException
        {
            SSHSessionInstance sshSessionInstance = getSSHSessionInstance();
            sshSessionInstance.stopLocalPortForwarding(getLocalSocketAddress());
        }

    }


    /**
     * デバッグ用のメイン関数.
     * Usage : <local-port>:<remote-host><remote-port>  <user>/<password>@<server-host>:<server-port>
     * @param args
    */
    public static void main(String[] args)
    {
        if ( args.length < 2)
        {
            System.out.println("Usage : <local-port>:<remote-host>:<remote-port>  <user>/<password>@<server-host>:<server-port>");
            return ;
        }

        System.out.println("args[0]=" + args[0]);
        System.out.println("args[0]=" + args[1]);

        String localAddress = "0.0.0.0";
        String localPort = args[0].split(":")[0];
        String remoteHost = args[0].split(":")[1];
        String remotePort = args[0].split(":")[2];

        String user = args[1].split("@")[0].split("/")[0];
        String password = args[1].split("@")[0].split("/")[1];

        String serverHost = args[1].split("@")[1].split(":")[0];
        String serverPort = args[1].split("@")[1].split(":")[1];


        Properties properties = new Properties();

        properties.put( DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_LOCAL_ADDRESS, localAddress );
        properties.put( DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_LOCAL_PORT, localPort );

        properties.put( DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_TARGET_HOST, remoteHost );
        properties.put( DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_TARGET_PORT, remotePort );

        properties.put( DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_SERVER_USER, user );
        properties.put( DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_SERVER_PASSWORD, password );

        properties.put( DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_SERVER_HOST, serverHost );
        properties.put( DNSSubwayConstants.CONST_PROP_KEY_DNS_SUBWAY_GW_SSH_TUNNEL_SERVER_PORT, serverPort );

        try
        {
            SSHSessionInstance sshSessionInstance = new SSHSessionInstance(serverHost, Integer.parseInt(serverPort), user, password, properties);

            // // とりあえず、UDPリゾルバをサブリゾルバに設定する.
            Properties resolverProperties = new Properties();
            resolverProperties.setProperty(LoulanDNSConstants.PROP_KEY_RESOLVER_OUTBOUND_SERVER_HOST_PRIMARY, "8.8.8.8"  );
            resolverProperties.setProperty(LoulanDNSConstants.PROP_KEY_RESOLVER_OUTBOUND_SERVER_PORT_PRIMARY, "53"  );
            IDNSResolverInstance subResolverInstance = new UDPResolverInstanceImpl(resolverProperties);


            SSHGatewayImpl sshGW = new SSHGatewayImpl(sshSessionInstance, subResolverInstance);
            sshGW.init(properties);

            sshGW.open();

            Thread.sleep(Long.MAX_VALUE);
        }
        catch( DNSServiceCommonException | InterruptedException exception)
        {
            exception.printStackTrace();
        }

    }
    

}
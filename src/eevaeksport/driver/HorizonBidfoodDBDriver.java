package eevaeksport.driver;

import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.sql.Connection;
import java.sql.Date;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.text.NumberFormat;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Properties;
import java.util.StringTokenizer;
import java.util.TreeMap;
import java.util.Vector;

import org.apache.log4j.PropertyConfigurator;

import eevaeksport.Agent;
import eevaeksport.CustProd;
import eevaeksport.Customer;
import eevaeksport.DealerProduct;
import eevaeksport.Debt;
import eevaeksport.EksportFrame;
import eevaeksport.EksportPanel;
import eevaeksport.MatrixLine;
import eevaeksport.Product;
import eevaeksport.manager.ManagerData;
import eevaeksport.util.Converter;

/**
 * Title:        Eeva eksport
 * Description:
 * Copyright:    Copyright (c) 2002
 * Company:
 * @author Tarmo Tubro''
 * @version 1.0
 */

public class HorizonBidfoodDBDriver extends AbstractDBDriver  implements Manager,Promo, BulkUpdater, Discounter,PictureMaker {
  public HorizonBidfoodDBDriver(EksportPanel parent){
    super(parent);
    this.subjectFilesTo = parent.getString("filemsg");
    String databaseDriverName = "sun.jdbc.odbc.JdbcOdbcDriver";
     PropertyConfigurator.configure("log4j.properties");
    try {
      Class.forName(databaseDriverName).newInstance();
    } catch (Exception e){
       parent.showError(e);
    }
    
    user =  getParent().getProps().getProperty("rest.user");
    pass = getParent().getProps().getProperty("rest.pass");
    rcompany = getParent().getProps().getProperty("rest.company");
    nodebt = new Vector();
   String nd = getParent().getProps().getProperty("nodebt.list");
   if(nd != null){
	   StringTokenizer st = new StringTokenizer(nd,",");
	   while(st.hasMoreTokens()){
		   nodebt.add(st.nextToken());
	   }
   }
    
  }

  String user =  null;
  String pass = null;
  String rcompany = null;
  Vector nodebt = null;
  
  public void connectionUp(){
  }
  
  public Vector getLastThreeData() {
	    Vector result = new Vector();
	    
	    String sql = 
	        "WITH RankedDates AS (" +
	        "    SELECT DISTINCT " +
	        "        K.kods AS kood, " +
	        "        G.PK_ADRESE AS abi, " +
	        "        D.DAT_DOK AS kuupaev, " +
	        "        D.PK_DOK, " +
	        "        DENSE_RANK() OVER ( " +
	        "            PARTITION BY K.kods, G.PK_ADRESE " +
	        "            ORDER BY D.DAT_DOK DESC " +
	        "        ) AS date_rank " +
	        "    FROM BIDFLV7991.DPIRMDOK D " +
	        "    INNER JOIN BIDFLV7991.NDOK r ON r.PK_DOK = D.PK_DOK " +
	        "    LEFT JOIN BIDFLV7991.NNOM N ON r.PK_NOM = N.PK_NOM " +
	        "    LEFT JOIN BIDFLV7991.NDOKG G ON D.PK_DOK = G.PK_DOK " +
	        "    LEFT JOIN BIDFLV7991.DKLIENTS K ON D.PK_KLIENTS = K.PK_KLIENTS " +
	        "    WHERE D.DAT_DOK > GETDATE() - 60 " +
	        "      AND N.kods IS NOT NULL " +
	        ") " +
	        "SELECT " +
	        "    rd.abi, " +
	        "    rd.kood AS klient, " +
	        "    N.kods AS toode, " +
	        "    D.DOK_NR AS doknr, " +
	        "    r.DAUDZ AS kogus, " +
	        "    rd.kuupaev " +
	        "FROM RankedDates rd " +
	        "INNER JOIN BIDFLV7991.DPIRMDOK D ON rd.PK_DOK = D.PK_DOK " +
	        "INNER JOIN BIDFLV7991.NDOK r ON r.PK_DOK = D.PK_DOK " +
	        "LEFT JOIN BIDFLV7991.NNOM N ON r.PK_NOM = N.PK_NOM AND r.RN_VEIDS IN (0, 3, 5) " +
	        "LEFT JOIN BIDFLV7991.NVIEN VIEN ON r.PK_VIEN = VIEN.PK_VIEN " +
	        "WHERE rd.date_rank <= 5 " +
	        "  AND r.DAUDZ != 0 " +
	        "  AND N.kods IS NOT NULL " +
	        "ORDER BY rd.kood, rd.abi, rd.kuupaev DESC, N.NOSAUK, N.kods, r.DAUDZ";

	    try (Connection con = getNewConnection();
	         PreparedStatement st = con.prepareStatement(sql);
	         ResultSet rs = st.executeQuery()) {

	        while (rs.next()) {
	            String abi = rs.getString("abi");
	            String kood = rs.getString("klient");
	            
	            if (kood != null) kood = kood.trim();
	            
	            String formattedAbi = (abi != null && abi.trim().length() > 0) 
	                                ? "_" + abi.trim() 
	                                : "";
	                                
	            String accountnum = kood + formattedAbi;

	            MatrixLine ml = new MatrixLine();
	            ml.setCustID(accountnum);
	            
	            String toode = rs.getString("toode");
	            String doknr = rs.getString("doknr");
	            
	            ml.setProdID(toode != null ? toode.trim() : "");
	            ml.setPrice(rs.getDouble("kogus"));
	            ml.setStartDate(rs.getDate("kuupaev") + "");
	            ml.setLineinfo(doknr != null ? doknr.trim() : "");
	            
	            result.add(ml);
	        }
	    } catch (Exception e) {
	        e.printStackTrace();
	    }
	    
	    return result;
	}
  
  
  public String getSaveDebtInfo() {
   	return null;
   }


  public Vector getFixedAssortmentData() {
      Vector lines = new Vector();
      return lines;
}

  public Vector getPriceMatrixData() {
	  Vector lines = new Vector();
	  
	String sql = " SELECT  N.KODS as toode,[CENA] as hind ,[NO_DAT] as algus ,[LIDZ_DAT] as lopp , " +
   " k.KODS as klient,H.[PK_GRUPA] as clgrupp,datediff(day,[NO_DAT] , [LIDZ_DAT]) as paevi , AKCIJA as camp " +
    " FROM [BIDFLV7991].[NCEN]  H  inner join  BIDFLV7991.DKLIENTS K ON H.PK_KLIENTS=K.PK_KLIENTS  "
    + "inner join  BIDFLV7991.NNOM n on n.PK_NOM= h.PK_NOM where GETDATE()"
    + " between NO_DAT and LIDZ_DAT and year(NO_DAT) != 3000";
	  Statement st = null;
      try {
    	 
        connectionUp();
        Connection       con = getNewConnection();
        
        st = con.createStatement();
        ResultSet rs = st.executeQuery(sql);

        while (rs.next()) {
          String prodID = rs.getString("toode").trim();
          double price = rs.getDouble("hind");
          String algus = rs.getString("algus");
          String lopp = rs.getString("lopp");
        
          String custID = rs.getString("klient");//.trim();
          String clgr = rs.getString("clgrupp");//.trim();
          int paevi = rs.getInt("paevi");
          int camp =rs.getInt("camp");
          
          
          MatrixLine mline = new MatrixLine();

     
			
          if (custID != null && custID.trim().length() > 0 && !custID.trim().equals("1")) {
            mline.setCustID(custID.trim());
          }else if ( clgr != null && clgr.trim().length() > 0) {
                mline.setCliGroup("G" + clgr.trim());
          }

          if (prodID != null && prodID.trim().length() > 0) {
            mline.setProdID(prodID.trim());
          }
      
          if(paevi < 125){
	
          if (lopp != null) {
     				mline.setEndDate(lopp.substring(0, 10));
     			}
     	  if (algus != null) {
     				mline.setStartDate(algus.substring(0, 10));
     			}
     	  }
          if(camp == 1) {
           	 if (algus != null) {
     				mline.setStartDate(algus.substring(0, 10));
     			}	
           }	  
     	  
          mline.setPrice(price);

          if(mline.getCustID() != null || mline.getCliGroup() != null){
              lines.add(mline);
          }
     	
        }

        
        
        
        
  	  // võtame välja need mis on aktiivsed - kui on Klient ja kaup konkreetselt 
        String sql2 = "   SELECT  N.KODS AS prodid , '' as custid ,  CENA.PK_CENVEID as clgroup, " +
  "    0 AS discount  ,  CENA.CENA AS price , CENA.NO_DAT as algus , CENA.LIDZ_DAT  as lopp , " +
	"	 datediff( day,CENA.NO_DAT , CENA.LIDZ_DAT)  as paevi ,AKCIJA as camp " +
  "		  FROM   BIDFLV7991.NCEN CENA, BIDFLV7991.NNOM N, BIDFLV7991.NCENVEID CV, BIDFLV4454.SVALUTAS VAL  WHERE " +
  "		  CENA.PK_NOM=N.PK_NOM AND CENA.PK_CENVEID=CV.PK_CENVEID AND  " +
  "		  CENA.PK_VAL=VAL.PK_VAL AND N.STATUSS = 0 AND CV.STATUSS = 1 AND " + 
  "		 CENA.NO_DAT <= getdate()+1  AND  " +
  "		  CENA.LIDZ_DAT >= getdate()-1   AND CV.TIPS IN (0)  and VAL.KODS = 'EUR' " +
	"		   and  CENA.PK_CENVEID not in ( 1 ) order by  N.KODS";

       
   
                   st = con.createStatement();
                   rs = st.executeQuery(sql2);


              	                  while (rs.next()) {
              	                	  String prodID = rs.getString("prodid");
              	                          String clgroup = rs.getString("clgroup");
              	                          double price = rs.getDouble("price");
              	                      
              	                          String algus = rs.getString("algus");
              	                          String lopp = rs.getString("lopp");
              	                          int paevi = rs.getInt("paevi");
              	                        int camp =rs.getInt("camp");
              	                      
              	                          
              	                          MatrixLine mline = new MatrixLine();
              	                          
              	                    //KLIENDIGRUPP JA TOOTEGRUPP
              	                          if (clgroup != null && clgroup.trim().length() > 0) {
              	                                  mline.setCliGroup("P"+clgroup.trim());
              	                          }
              	                       
              	                          if (prodID != null && prodID.trim().length() > 0) {
              	                                  mline.setProdID(prodID.trim());
              	                          }
              	                     

              	                          if (price != 0) {
              	                                  mline.setPrice(price);
              	                          }
              	                        if(paevi < 125){
              	                      	
              	                          if (lopp != null) {
              	                     				mline.setEndDate(lopp.substring(0, 10));
              	                     			}
              	                     	  if (algus != null) {
              	                     				mline.setStartDate(algus.substring(0, 10));
              	                     			}
              	                     	  
              	                     	  }
              	                        if(camp == 1) {
              	                        	 if (algus != null) {
           	                     				mline.setStartDate(algus.substring(0, 10));
           	                     			}	
              	                        }
              	                          
              	                           if(mline.getPrice() > 0){
              	                        	   lines.add(mline);
              	                           }
              	                         
              	                  }


        
        
        rs.close();
        st.close();
        this.connectionDown();
      }
      catch (SQLException ex) {
      }
  System.out.println("Pmatrix "+ lines.size());	
	
	  return lines ;

  }
	  
	  
    
  
  public String getProductSortingData(){
   	return null;
   }

  public Vector getDebt(String agentCode) throws SQLException{
     return this.debt;
   }


  public String getAssortmentStr(Agent agent){
  	return null;
  }
  
  private TreeMap kogused = null;



 
 
 public String getSaveStockInfo(){
	  
	   kogused = new TreeMap();
		  
	   String cmd = "  SELECT  NN.KODS as toode , SUM(CASE WHEN V.STATUSS IN (0, 1, 3) THEN V.DAUDZ ELSE 0 END) AS stock,  \r\n" + 
		   		"		SUM(CASE WHEN V.STATUSS IN (1) THEN V.DAUDZ ELSE 0 END) AS DAUDZ, SUM(CASE WHEN V.STATUSS IN (0, 1) THEN V.DAUDZ2 ELSE 0 END) AS DAUDZ2, \r\n" + 
		   		"		V.PK_NOL as ladu  \r\n" + 
		   		"		FROM BIDFLV7991.NVOL V, BIDFLV7991.NNOM NN , BIDFLV7991.NVOLDAT DT WHERE \r\n" + 
		   		"		 V.DAT < getdate()  AND V.PK_NOMPART = DT.PK_NOMPART AND V.PK_NOL = DT.PK_NOL AND DT.DATB >= getdate()  AND V.STATUSS IN (0,1,3)\r\n" + 
		   		"		AND V.PK_NOM = NN.PK_NOM  and NN.ATLUZSK=1 \r\n" + 
		   		"		and V.PK_NOL in ('4') \r\n" + 
		   		"		GROUP BY V.PK_NOL, NN.KODS \r\n" + 
		   		"		ORDER BY V.PK_NOL, NN.KODS";


	       if (isDebug()) System.out.println(cmd);
	       StringBuffer products = new StringBuffer();
	       try {
             
	    	 Connection  con = getNewConnection();
	         Statement st = con.createStatement();
	         ResultSet rs = st.executeQuery(cmd);

	         while (rs.next()) {

	           String kood = rs.getString("toode").trim();
	           double seis = rs.getDouble("stock");
	           String dealer = rs.getString("ladu");
	           if(seis > 0){
	               products.append(kood +  ";");
	               products.append(" ;");
	               products.append(getParent().getNF().format(seis)   +  "\n"); // + dealer +  "\n");
	             kogused.put(kood, seis + "");
	           }
	         }
	       
	         rs.close();
	       
	       } catch (Exception e) {
	           getParent().showError(e);
	       }
	       
	       return products.toString();
	   }




              public String getDealerCustomerCSV(String agent){
               return null;
               }

                                                  public String  getCustProdDiscounts(Agent agent){
                                                   return null;
                                                   }


  /**
   *
   */
  public void connectionDown(){
  }

  
  public DealerProduct getDealerProductsList() {
       return null;
     }

  
  
  
  public TreeMap getAgents(){
	  
	  
    String cmd = "  SELECT M.PK_PARD AS agent, M.NOSAUK AS nimi  FROM  BIDFLV7991.NPARD M  WHERE "
    		+ "M.PAMVID IN (2110) AND M.STATUSS = 1 and len(NOSAUK) > 3 ";
    if (isDebug()) System.out.println(cmd);
    TreeMap agents = new TreeMap();
   
  // this.getPriceMatrixData();
    try {
    
    	Properties props = new Properties();
		try {
			props = EksportFrame.loadProps("asendajad.txt");

		} catch (Exception e) {
			e.printStackTrace();
		}
		
		Connection con = this.getNewConnection();
    	Statement stmt = con.createStatement();
    	ResultSet rs = stmt.executeQuery(cmd);
        while(rs.next()){
          Agent agent = new Agent(rs.getString("agent").trim());
          String name = rs.getString("nimi").trim();
          agent.setName(name + " " + agent.getID());
          agent.setIsPilot(true);
          
          agent.setLanguage("LAT");
          agent.setCountry("lv");
          agent.setPassWord("0000");
          String email = parent.parseFirstEmail(parent.getEmail(agent.getID()));
          if(email.length() > 3){
        	  agent.setEmail(email);
          }
         
          
          agent.setActive(true);
  		String agentAGENTS = props.getProperty("dub." +agent.getID());
		if(agentAGENTS != null){
           StringTokenizer stag = new StringTokenizer(agentAGENTS, ",");
	    while(stag.hasMoreTokens()){  	
         agent.addDubbler(stag.nextToken());
       //  System.out.println("Lisan Duubleid " + "dub." +agent.getID() + " " + agent.getDubbler().toString());
	       }
         }
		
		 agents1.put(agent.getID(), agent);
          agents.put(name+ " " + agent.getID(), agent);
        }
        rs.close();
        stmt.close();
        con.close();
    } catch (Exception e){
        getParent().showError(e);
      }
  /*  Agent aa = new Agent ("HOUSE1");
    aa.setName("HOUSE1");
    agents.put("HOUSE1", aa);
    */
    
   

  //  this.setBulkSales(agents1);
    return agents;
  }
  
   public TreeMap getCustomers(Agent agent){
	  
 
    String salessql = " SELECT K.KODS as klient ,A.PK_ADRESE as aid, round(SUM(summa_pv),0) AS summa,str(datepart(YYYY,D.DAT_DOK))+' '+str(datepart(mm,D.DAT_DOK)) as kuu " +
		 "  FROM   BIDFLV7991.DPIRMDOK D LEFT OUTER JOIN BIDFLV7991.DKLIENTS N ON D.PK_ESPATS=N.PK_KLIENTS " +
		 "  LEFT JOIN BIDFLV7991.DKLIENTS K ON D.PK_KLIENTS=K.PK_KLIENTS " +
		 "  JOIN BIDFLV7991.NDOKG G ON D.PK_DOK = G.PK_DOK " +
		 "  LEFT OUTER JOIN (SELECT PK_DOK, MAX(LAIKS) AS LAIKS FROM BIDFLV7991.SDOKEVNT GROUP BY PK_DOK) LASTEV ON LASTEV.PK_DOK = D.PK_DOK " +
		 "  LEFT OUTER JOIN BIDFLV7991.NADRESES A ON A.PK_ADRESE=G.PK_ADRESE,  BIDFLV4454.SVALUTAS V " +
		 "   WHERE D.PAMV_ID IN (2710,2720,2711,2721,2712,2786,2713,2737,2718,2728,18212,2745,2782,24501,2797,2798,2739,18086,2736,2783,2799,18091,15008,15011,2738,2792,2795,2742,2793,2796)" +
		"	AND D.PK_VAL=V.PK_VAL AND  D.DAT_DOK > getdate()-120 " +
		"	 AND D.PAMV_ID = 2711 AND  NOT (D.STATUSS = 4) and K.KODS is not null " +
		"	 GROUP BY K.KODS,A.PK_ADRESE,str(datepart(YYYY,D.DAT_DOK))+' '+str(datepart(mm,D.DAT_DOK)) " +
		"	  ORDER BY  K.KODS ASC " ;
  	


 

 String sqldebt = "	  select k.KODS AS klient,sum(D.SUMMA_APMP-D.SUMMA_PIESP) AS tasumata FROM   BIDFLV7991.DPIRMDOK  d " +
   " LEFT JOIN BIDFLV7991.DKLIENTS K ON D.PK_KLIENTS=K.PK_KLIENTS where  "
   + "(D.SUMMA_PIESP-D.SUMMA_APMP)!=0 AND d.APM_TERM < getdate()+1  and APM_TERM > getdate()-300  AND d.STATUSS !=4" +
	" group by k.KODS ";
 
 String sqldebtall = "	  select k.KODS AS klient,sum(D.SUMMA_APMP-D.SUMMA_PIESP) AS tasumata FROM   BIDFLV7991.DPIRMDOK  d " +
		   " LEFT JOIN BIDFLV7991.DKLIENTS K ON D.PK_KLIENTS=K.PK_KLIENTS where  (D.SUMMA_PIESP-D.SUMMA_APMP)!=0   and APM_TERM > getdate()-300"
		   + "  AND d.STATUSS !=4  group by k.KODS ";
 
 //    tal_visitationdays ,talspartnercode,

 int cou = 0;
 
 TreeMap customers = new TreeMap();
    TreeMap custMap = new TreeMap();
    Vector payers =  new Vector();
    
    HashMap<String, Double> overd = new HashMap();

    HashMap<String, Double> alld = new HashMap();
    HashMap salesres = new HashMap();
    	ResultSet rs1 ;
    	Statement stmr ;
    	
    	try{
    		
        	Connection con = this.getNewConnection(); 
        		 stmr = con.createStatement();
            	
                 rs1 = stmr.executeQuery(sqldebt);
                
                 while(rs1.next()){
                	String klient = rs1.getString("klient").trim();
                	double summa = rs1.getDouble("tasumata");
                	overd.put(klient, summa);
                }
                
               rs1.close();
               stmr.close();
               con.close();
        	}catch(Exception s){
        		s.printStackTrace();
        	}
    	
    	
    	try{
    		
        	Connection con = this.getNewConnection(); 
        		 stmr = con.createStatement();
            	
                 rs1 = stmr.executeQuery(sqldebtall);
                
                 while(rs1.next()){
                	String klient = rs1.getString("klient").trim();
                	double summa = rs1.getDouble("tasumata");
                	alld.put(klient, summa);
                }
                
               rs1.close();
               stmr.close();
               con.close();
        	}catch(Exception s){
        		s.printStackTrace();
        	}
    		
    	
    	try{
    		
    	Connection con = this.getNewConnection(); 
    		 stmr = con.createStatement();
        	
             rs1 = stmr.executeQuery(salessql);
            while(rs1.next()){
            	
            	String klient = rs1.getString("klient").trim() ;
            	String abi =  rs1.getString("aid");
            	
            	if(abi != null){
                    abi = 	"_" + abi.trim();
                    }else{
                    	abi = "";
                    }
            	
            	klient = klient + abi;
            	int summa = (int)rs1.getDouble("summa");
            	
            	String aeg = rs1.getString("kuu").trim();
            	String kuu = aeg.substring(0, 4).trim() ;
            	if(kuu.length() == 1){
            		kuu = "0" + kuu;
            	}
            	String aasta = aeg.substring(4).trim();
            	if(aasta.length() == 1){
            		aasta = "0" + aasta;
            	}
              if(salesres.get(klient) == null){
            	  salesres.put(klient,"   " + aasta + " : " + summa + " €" );
              }else{
            	  String asi = (String)salesres.get(klient);     	  
            	  salesres.put(klient,"   " + aasta + " : " + summa +" €|" + asi);
              }
            }
           rs1.close();
           stmr.close();
           con.close();
    	}catch(Exception s){
    		s.printStackTrace();
    	}
    
    
    
    
    try {

    	
    	 

    	String  cmd = "  SELECT\r\n" + 
    			"    K.NOSAUK AS nimi,\r\n" + 
    			"    K.PK_KLIENTS AS id,\r\n" + 
    			"    A.PK_ADRESE AS aid,\r\n" +
    			"    K.KODS AS kood,\r\n" + 
    			"    k.PK_CENVEID as hinnak ," +
    			" 	K.PK_GRUPA  AS hinnak2," +
    			"    K.REG_NR AS payer,\r\n" + 
    			"    K.ADRESE AS address,\r\n" + 
    			"    A.ADRESE AS address2,\r\n" + 
    			"    K.PK_PARD AS agent,\r\n" + 
    			"    K.APMTERM AS paym,\r\n" + 
    			"    K.KREDLIM AS credit,\r\n" + 
    			"    K.LIC_NR AS licence,\r\n" + 
    			"    K.LIC_IZDAT AS lepalg,\r\n" + 
    			"    K.TELEFONS AS phone,\r\n" + 
    			"    K.MOBTEL AS mphone,\r\n" + 
    			"    K.EPASTS AS email\r\n" + 
    			"FROM BIDFLV7991.DKLIENTS K\r\n" + 
    			"LEFT JOIN BIDFLV7991.NADRESES A\r\n" + 
    			"    ON A.PK_KLIENTS = K.PK_KLIENTS\r\n" + 
    			"    AND A.LEG_ADR = 2\r\n" + 
    			"WHERE K.STATUSS = 0\r\n" + 
    			"  AND K.PK_DOKT IS NOT NULL\r\n" + 
    			"  AND K.PAMV_ID NOT IN (1810, 11970)\r\n" + 
    			"  AND K.TIPS IN (3, 4, 6)\r\n" + 
    			"  AND K.DBKRPAZ = 1\r\n" + 
    			"  AND a.PK_LIG != '' " + // eping peab olema täidetud.
    			" ORDER BY K.NOSAUK ASC" ;
     
    //  if (isDebug()) System.out.println(cmd);
       
    	
    	
    	Connection con = this.getNewConnection();
    	Statement stmt =con.createStatement();
      ResultSet rs = stmt.executeQuery(cmd);
      
      while(rs.next()){


      	cou++;
    	  String name = (rs.getString("nimi").trim());
        String abi  =  rs.getString("aid");
        
        if(abi != null){
        abi = 	"_" + abi.trim();
        }else{
        	abi = "";
        }
        String kood = rs.getString("kood").trim();
        String accountnum = kood +  abi;
        Customer cust = new Customer(accountnum);
        cust.setPayer(kood);
        cust.setGroup(kood);
        
        boolean olemas = false;
        int  hinnak = rs.getInt("hinnak");
        if ( hinnak  > 0 && hinnak != 1) {
        	cust.setGroup(cust.getGroup() + "|P" + hinnak + "");
        	olemas = true;
        }
        
        int  hinnak2 = rs.getInt("hinnak2");
        if ( hinnak2  > 0 && hinnak2 != 1) {
        	if(!olemas) {
        	 cust.setGroup("G"+hinnak2 + "");
        	}else {
        		cust.setGroup(cust.getGroup() + "|G" + hinnak2);
        	}
        	
        }
        if(salesres.get(accountnum) != null){
        	cust.setInfo("CHART Sales :|Year Month|Sales EUR|" + salesres.get(accountnum) );
        }
        
        
        if(overd.get(kood) != null){
        	cust.setDebt(overd.get(kood));
        }
        
        if(alld.get(kood) != null){
        	cust.setUsedCredit(alld.get(kood));
        }
        
        cust.restName = name;
        
        name = Converter.enCodeEst(name);
       
        cust.setName(name);
         
        String payer = rs.getString("payer");
        if(payer != null && payer.trim().length() > 0){
        	//cust.setPayer(payer.trim());
        }else{
        	//cust.setPayer(accountnum);
        }
       
 
        
     //  String aadr = rs.getString("address");
       String aadr = rs.getString("address2");
       
 
        if (aadr != null) {
        	String asi = aadr.trim();
        	if(asi.toLowerCase().indexOf("latvija") != -1){
        		try{
        			asi = asi.substring(0,asi.toLowerCase().indexOf("latvija")-1).trim();
           	}catch (Exception k){
        		}
        	}
         	 name = name + " " + Converter.enCodeEst(asi.replace('\n',' '));
             cust.setAddress(Converter.adressLink(Converter.enCodeEst(asi.replace('\n',' ')),"Latvia").
          		  replaceAll("\\r\\n|\\r|\\n", " "));
        	
        	   int koma = asi.lastIndexOf(",");
               if(koma != -1){
            	   String indeks = asi.substring(koma+1);
                   
                   if (indeks != null && indeks.length() > 0){
                     cust.restZipCode = indeks.trim();
                   }
                   asi = asi.substring(0, koma);
                   koma = asi.indexOf(",");
                   if(koma != -1){

                   	String tanav = asi.substring(0,koma);
                       if (tanav != null && tanav.length() > 0){
                         cust.restStreet = tanav.trim();
                       }    	   
                       asi = asi.substring(koma+1);
                       
                     try{
                    	 String linn = asi.substring(0 ,asi.length()-1);
                         if (linn != null && linn.length() > 0){
                           cust.restCity = linn.trim();
                         } 
                     }catch(Exception k){
                    	 
                     }
                   }
               }
        }
        	

        name = name + " " + accountnum;
        cust.setName(name);
        
        String agen = rs.getString("agent");
        if (agen != null) {
        	
        	//paneme kõigile kõik kylge 
        	
      Iterator itera =  this.getAgents1().keySet().iterator();
      
      while (itera.hasNext()){
    	  Agent agg = ((Agent)this.getAgents1().get(itera.next()));
    	  cust.addAgent(agg);
      }
          cust.addAgent(new Agent(agen.trim())); 
         
          
          //callcentri tytrikud saavad kõik kätte 
          
          if (agen != null && agen.trim().length()>0){
				Agent agg = ((Agent)this.getAgents1().get(agen.trim()));
				
				
				if(agg != null && agg.getDubbler().size()>0){
					for (int i = 0 ; i < agg.getDubbler().size() ; i++){
						cust.addAgent(new Agent((String)agg.getDubbler().elementAt(i)));
					}
				}
			}
          
        }
        
       
      
        String term = rs.getString("paym");
        if(term != null && term.trim().length() >0){
        	cust.setPaymTerm(term);	
        }
        

        double  credit = rs.getDouble("credit");
        if(credit != 0){
     	   cust.setCredit(((int)credit)+"");
        }
          
        
       
        String licence = rs.getString("licence");
        if (licence != null && licence.trim().length()>0) {
        		cust.setLicence(licence.trim());
        }
        
        String info = rs.getString("phone");
        if (info != null && info.trim().length()> 2) {
           if (info.trim().endsWith(",")){
        	   info = info.substring(0,info.length()-1);
           }
           if (info.trim().startsWith(",")){
        	   info = info.substring(1);
           }
        	cust.setPersonalData("Tel:"+ info.trim());
        }
        
        String mphone = rs.getString("mphone");
        if (mphone != null && mphone.trim().length()>0) {
        	if(cust.getPersonalData() != null && cust.getPersonalData().trim().length() > 0 ){
        		 cust.setPersonalData(cust.getPersonalData()+"|" + "Tel:"+ mphone.trim());
        	}else{
        		 cust.setPersonalData( "Tel:"+ mphone.trim());
        	}
        }
        
        
        String confmail = rs.getString("email");
        if (confmail != null && confmail.trim().length()>0) {
        	if(cust.getPersonalData() != null && cust.getPersonalData().trim().length() > 0 ){
        		 cust.setPersonalData(cust.getPersonalData()+"|" + confmail.trim());
        	}else{
        		 cust.setPersonalData(confmail.trim());
        	}
        }
        
          
        boolean laks = true;
                    if((payer == null || payer.trim().length() == 0) && payers.contains(cust.getID())){
                    	//laks = false;
                    }
                    
                    if(laks){
                        customers.put(name, cust);
                        custMap.put(cust.getID(),cust);	
                    }
      }
      
      

      String sql = "	  select k.KODS AS klient,d.DOK_NR AS number,d.DOK_NR2 AS number2 ,d.DOK_SERIJA  as seria,APM_TERM AS maksepaev,(D.SUMMA_APMP-D.SUMMA_PIESP) AS tasumata, " +
      "  DAT_DOK AS kuupaev , datediff(day,APM_TERM,getdate()) AS yle FROM   BIDFLV7991.DPIRMDOK  d  " +
       "  LEFT JOIN BIDFLV7991.DKLIENTS K ON D.PK_KLIENTS=K.PK_KLIENTS where "
       + " (D.SUMMA_PIESP-D.SUMMA_APMP)!=0 and APM_TERM > getdate()-300    AND d.STATUSS !=4 ";
                   
                rs = stmt.executeQuery(sql);
                      while(rs.next()){
                        Debt debt = new Debt();
                        String saaja = rs.getString("klient").trim();
                        debt.setCustID(saaja);
                        debt.setPayerID(saaja);
                        
                        String number = rs.getString("number").trim();

                        String number2 = rs.getString("number2");
                        String seria = rs.getString("seria");
                        if(number2 != null && seria != null && seria.trim().length() > 0){
                        	number = seria + number2.trim();
                        }
                        debt.setDoknr(number);
                        debt.setDuedate(rs.getDate("maksepaev"));
                        debt.setSum(rs.getDouble("tasumata"));
                        debt.setDate(rs.getDate("kuupaev"));
                        debt.setDue(rs.getString("yle"));
                        boolean addDebt = true;
                        if(nodebt.contains(saaja)){
                        	addDebt = false;
                        }
                 
                        if(addDebt){
                            this.debt.addElement(debt);
    	                        	
                        }
                      }

           rs.close();
           stmt.close();
           con.close();
    } catch (Exception e){
      getParent().showError(e);
    }
    
    return customers;
  }


  
  private Connection getNewConnection() throws SQLException{
    return DriverManager.getConnection(getParent().getProps().getProperty("dsn.url"), getParent().getProps().getProperty("dsn.user"), getParent().getProps().getProperty("dsn.pass"));
  }

    public String getDistribution() {
        return null;
      }


  public TreeMap getProdGroups() throws SQLException {

    Connection con = getNewConnection();
    TreeMap   tm = new TreeMap();
     
    String sql = " 	SELECT  G.PK_NOMGR AS kood, G.NOSAUK AS nimi  FROM   BIDFLV7991.NNOMGR G  inner join  BIDFLV7991.NNOM  t on t.PK_NOMGR = g.PK_NOMGR " + 
    		"  WHERE G.STATUSS = 0 group by G.PK_NOMGR ,G.NOSAUK";
    Statement st = con.createStatement();
    ResultSet rs = st.executeQuery(sql);

    while (rs.next()) {
      String liik = rs.getString("kood").trim();
      String nimi = rs.getString("nimi").trim();
        tm.put(liik,  Converter.enCodeEst(nimi));
    }
   
    rs.close();
    st.close();
    con.close();
    return tm;
}

  
  public TreeMap getProdGroupsSecond() throws SQLException {
    TreeMap   tm = new TreeMap();
    return tm;
  }

  public TreeMap getAgents1() {
		return agents1;
	}

  private TreeMap agents1 = new TreeMap();


  
  public TreeMap getProducts(Agent agent){

	  String cmd = "select  BRIDIN as goes, t.KODS as  itemid,t.NOSAUK  AS nimetus, t.M_ATT12 AS kastis,1 AS alusel , bar.BAR_KODS AS ean ,PK_NOMGR AS grupp,\r\n" + 
	  		"	  		 yh.kods As unit , op.daudz as optam, md.daudz as maxdisc ,t.descr as info, oh.daudz as omahind,"
	  		+ " ac.PK_NIPASR as promo , (case when aw.datums + 90 > getdate() then ad.PK_NIPASR else 0 end) as newprod \r\n" + 
	  		"	  			 from BIDFLV7991.NNOM  t LEFT OUTER JOIN BIDFLV7991.NBARKODS bar ON bar.PK_NOM=t.PK_NOM AND bar.IS_MAIN = 1\r\n" + 
	  		"	  			 LEFT OUTER JOIN BIDFLV7991.NVIEN yh ON t.PK_VIEN=yh.PK_VIEN \r\n" + 
	  		"				 left join BIDFLV7991.nipasr md on md.PK_NOM=t.PK_NOM and md.PK_NIPAS = 20\r\n" + 
	  		"	  			 left join BIDFLV7991.nipasr oh on oh.PK_NOM=t.PK_NOM and oh.PK_NIPAS = 19\r\n" + 
	  		"	  			 left join BIDFLV7991.nipasr op on op.PK_NOM=t.PK_NOM and op.PK_NIPAS = 5\r\n" + 
	  		"	  			 left join BIDFLV7991.nipasr ac on ac.PK_NOM=t.PK_NOM and ac.PK_NIPAS = 25\r\n" +
	  		"	  			 left join BIDFLV7991.nipasr aw on aw.PK_NOM=t.PK_NOM and aw.PK_NIPAS = 3\r\n" +
	  		"	  			 left join BIDFLV7991.nipasr ad on ad.PK_NOM=t.PK_NOM and ad.PK_NIPAS = 26\r\n" +
	  		"	  			  where  t.STATUSS = 0 ";
    
	  
    getSaveStockInfo();
    
   // if (isDebug()) System.out.println(cmd);
    TreeMap products = new TreeMap();
   
    try {
    	
        String hsql =  "  SELECT  N.KODS AS toode, CENA.CENA AS hind " +
    		 " FROM   BIDFLV7991.NCEN CENA, BIDFLV7991.NNOM N, BIDFLV7991.NCENVEID CV, BIDFLV4454.SVALUTAS VAL  WHERE  " +
    		 " (CENA.PK_NOM=N.PK_NOM) AND (CENA.PK_CENVEID=CV.PK_CENVEID) AND  " +
    		 " (CENA.PK_VAL=VAL.PK_VAL) AND (( ( (N.STATUSS = 0) ) AND ( (CV.STATUSS = 1) ) AND "
    		 + "( (CENA.PK_CENVEID = 1) ) AND ( (CENA.NO_DAT <= getdate()+1) ) AND  " +
    		 " ( (CENA.LIDZ_DAT >= getdate()-1) ) )) AND (CV.TIPS IN (0))  and VAL.KODS = 'EUR'";
 	
    	
    Connection con = this.getNewConnection();
   	Statement stmt =  con.createStatement();
    ResultSet   rs = stmt.executeQuery(hsql);
  HashMap<String, Double> hinnad = new HashMap<String, Double>();
  
   
    while(rs.next()){
    	   String kood = rs.getString("toode").trim();
    	   double hh = rs.getDouble("hind");
    	   	hinnad.put(kood, hh);
    }
    rs.close();
    
    
      rs = stmt.executeQuery(cmd);
      while(rs.next()){

    	  String ok = rs.getString("goes");
    	  
    	  
        String kood = rs.getString("itemid").trim();
        Product prod = new Product(kood);
        String nimetus = rs.getString("nimetus").trim()  ;
      
     nimetus =  Converter.enCodeEst(nimetus);
    if(kogused.get(kood) != null){
    	prod.setStock(Double.parseDouble((String)kogused.get(kood)));
    } else {
    	prod.setStock(0);// kui see maha võtta siis läheb mustaks nimetus
    }
       prod.setInCases(rs.getDouble("kastis"));
       
       boolean goes = false;
       if(hinnad.get(kood) != null){
    	   prod.setPrice(hinnad.get(kood));
    	   goes = true;
       }
        
       if(ok != null && ok.contains("DELISTED")) {
 		  goes = false;
 	   }
       
        String ean = rs.getString("ean");
        if(ean != null && ean.trim().length()>4){
        prod.setEAN(ean);
        }
        String grp = rs.getString("grupp");
        if(grp != null){
        	  prod.setGroup(grp.trim());  	
        }
        
        
      prod.setName(nimetus + " " + kood);
   
      String unit = rs.getString("unit");
      if(unit!=null && unit.trim().length()>0){
          prod.setUnit(unit);
        }
      
      double opt = rs.getDouble("optam");
      if(opt > 0.05) {
         prod.setOptAmountInUnits(opt);
      } else {
    	  prod.setOptAmountInUnits(1); 
      }
      
       prod.setVat("21");
    
       prod.setMaxDiscount(-1);

    	String discou = rs.getString("maxdisc");
    	if(discou != null && discou.trim().length()>0){
          prod.setMaxDiscount(Double.parseDouble(discou));
         }
       
    	String info = rs.getString("info");
    	if(info != null && info.trim().length()>0){
          prod.setPartii("Pirkimai: " + info.replaceAll("\\r\\n|\\r|\\n", " ").trim());
         }
    	
    	int promo = rs.getInt("promo");
    	if(promo == 83 || promo == 93) {
    		prod.setStatusTop("1");
    	}
    	int newprod = rs.getInt("newprod");
    	if(newprod == 85) {
    		System.out.println("new prod " +  nimetus);
    		prod.setStatusNew("1");
    	}
    	
    	if(goes) {
          products.put(nimetus, prod);
    	}
      
      }
      rs.close();
      stmt.close();
      con.close();
    } catch (Exception e){
      getParent().showError(e);
    }
	
    
    return products;
  }





	    

  public Vector getCustomerProductsList(String agentCode){
	    Vector custProds = new Vector();
	    //if (true) return custProds ;
	 int counter = 1;

	 String cmd = " SELECT  PK_ADRESE as abi, K.kods as klient,N.kods as prodid ,r.DAUDZ as qty,D.DAT_DOK AS lastdate ,max(r.CENA) as hind ,max(D.DOK_NR) as dok " +
	 " FROM   BIDFLV7991.NDOK r LEFT OUTER JOIN BIDFLV7991.NNOM N ON r.PK_NOM=N.PK_NOM AND r.RN_VEIDS IN (0,3,5)  " +
	 " LEFT OUTER JOIN BIDFLV7991.NVIEN VIEN ON r.PK_VIEN=VIEN.PK_VIEN, BIDFLV7991.DPIRMDOK D " +
	 " LEFT JOIN BIDFLV7991.NDOKG G ON D.PK_DOK = G.PK_DOK " +
	 " LEFT JOIN BIDFLV7991.DKLIENTS K ON D.PK_KLIENTS=K.PK_KLIENTS "+
	 " WHERE r.PK_DOK=D.PK_DOK AND D.DAT_DOK > getdate()-90 AND D.PAMV_ID = 2711 and N.kods is not null " +
	 " GROUP BY K.KODS,PK_ADRESE,N.NOSAUK,N.KODS  ,D.DAT_DOK ,r.DAUDZ " +
	 " ORDER BY K.KODS,N.NOSAUK,N.KODS  ,D.DAT_DOK ,r.DAUDZ " ;


	    try {
        Connection con = this.getNewConnection();
	    Statement stmt =  con.createStatement();
	      ResultSet rs = stmt.executeQuery(cmd);
	      counter++;
	      while(rs.next()){
	    	  String abi =  rs.getString("abi");
          	
          	if(abi != null){
                  abi = 	"_" + abi.trim();
                  }else{
                  	abi = "";
                  }
	        String kliendikood = rs.getString("klient").trim() + abi;
	        String tootekood = rs.getString("prodid").trim();
	        double kogus = rs.getDouble("qty");
	  
	        String lastdate = rs.getString("lastdate").substring(0,10);
	                 lastdate = lastdate.substring(5,10);
	                 double hind = rs.getDouble("hind");
	     	        String bill = rs.getString("dok");          
	        CustProd cp = new CustProd(kliendikood, tootekood, kogus ,0 ,0,lastdate,hind,0,0," ");
	        cp.setAbiKood(bill);
	        custProds.add(cp);

	      }
	      rs.close();
	      stmt.close();
	      con.close();
	    } catch (Exception e){
	      getParent().showError(e);
	      if(counter< 4){
	      	try{
	      		Connection con = this.getNewConnection();
	    	    Statement stmt =  con.createStatement();
	        	 ResultSet rs = stmt.executeQuery(cmd);
	             counter++;
	             while(rs.next()){
	               String kliendikood = rs.getString("orderaccount").trim();
	               String tootekood = rs.getString("itemid").trim();
	               String lastdate = rs.getString("lastdate").substring(0,10);
	                        lastdate = lastdate.substring(5,10);
	               CustProd cp = new CustProd(kliendikood, tootekood, 0 ,0 ,0,lastdate,0,0,0," ");

	               cp.setRedline(rs.getString("date"));
	               custProds.add(cp);
	             }
	             rs.close();
	             stmt.close();
	             con.close();
	             
	      	}catch (Exception ee){

	      	}

	      }
	    }
	    return custProds;
	  }





  public double getSalary(String agentCode) {
      setSales(0);
      return 0;
    }

  public void setBulkSales(Map agents){
 
   
     String cmd ="  SELECT K.PK_PARD as agent , round(SUM(summa_pv),0) AS summa " +
		"   FROM   BIDFLV7991.DPIRMDOK D LEFT OUTER JOIN BIDFLV7991.DKLIENTS N ON D.PK_ESPATS=N.PK_KLIENTS " +
		"   LEFT JOIN BIDFLV7991.DKLIENTS K ON D.PK_KLIENTS=K.PK_KLIENTS " +
		"   JOIN BIDFLV7991.NDOKG G ON D.PK_DOK = G.PK_DOK " +
		"   LEFT OUTER JOIN (SELECT PK_DOK, MAX(LAIKS) AS LAIKS FROM BIDFLV7991.SDOKEVNT GROUP BY PK_DOK) LASTEV ON LASTEV.PK_DOK = D.PK_DOK " +
		"   LEFT OUTER JOIN BIDFLV7991.NADRESES A ON A.PK_ADRESE=G.PK_ADRESE, BIDFLV4454.SVALUTAS V " +
		"    WHERE D.PAMV_ID IN (2710,2720,2711,2721,2712,2786,2713,2737,2718,2728,18212,2745,2782,24501,2797,2798,2739,18086,2736,2783,2799,18091,15008,15011,2738,2792,2795,2742,2793,2796) " +
		"	AND D.PK_VAL=V.PK_VAL AND  YEAR(D.DAT_DOK) = YEAR( getdate()) and  MONTH(D.DAT_DOK) = MONTH( getdate())  " +
		"	 AND D.PAMV_ID = 2711 AND  NOT (D.STATUSS = 4) and K.PK_PARD !='' " +
		"	 GROUP BY K.PK_PARD " +
		"	  ORDER BY  K.PK_PARD ASC";

      //  if (isDebug()) System.out.println(cmd);
           try {
        	   Connection con =  this.getNewConnection();
               Statement stmt = con.createStatement();
               ResultSet	      rs = stmt.executeQuery(cmd);
               while(rs.next()) {
                 String agentID = rs.getString("agent").trim();
                 Agent agent = (Agent)agents.get(agentID);
                 if (agent != null){
                   agent.setMonthSales((int)rs.getDouble("summa"));
                 }
               }
               rs.close();
               con.close();
           } catch (Exception e) {
               getParent().showError(e);
            }
         }

   
    
    
    public double getFoodSales(String agentCode) throws SQLException{
      return 0;
    }

    public double getAlcoSales(String agentCode) throws SQLException{
      return 0;
    }

    public ManagerData getManagerData() throws SQLException{
      
      return null;
    }


    private TreeMap brandplans = null; 

    public double getPromoSales(String agentCode, int nr) throws SQLException{
      return 0;
    }


  public String getStartingTime(){
    Calendar cal = Calendar.getInstance();
    cal.add(Calendar.MONTH, - Integer.parseInt(getParent().getProps().getProperty("months")));
    int month = cal.get(Calendar.MONTH) + 1;
    String day = String.valueOf(cal.get(Calendar.DAY_OF_MONTH));
    String sqlDate = cal.get(Calendar.YEAR) + "-" + month + "-" + day;
    return sqlDate;
  }

  public String getDriverVersion(){
    return "HorizonBidfood";
  }

  public String getSubjectFilesTo(){
    return this.subjectFilesTo;
  }

  public String getPilotDayData(Agent agent){



	       String sql2 =  "SELECT sal.orderid AS arve, sal.orderdate AS kuupaev,cus.name AS klient, count(rid.itemid) AS summa  " +
	    " FROM perinttelematable sal INNER JOIN custtable cus ON sal.CUSTACCOUNT=cus.accountnum  " +
	    " INNER JOIN perinttelemaline rid ON sal.orderid=rid.orderid  WHERE sal.dataareaid='dun' AND cus.dataareaid='dun'  AND rid.dataareaid='dun' AND cus.salesrep ='" + agent.getID() + "' AND " +
	    " sal.ORDERDATE > getdate()-0.8  and referenceno = '' GROUP BY sal.orderid, sal.orderdate , cus.name ORDER BY sal.orderdate";

	    StringBuffer sb = new StringBuffer();
	    sb.append("\n\n\n Vormistatud tellimused:\n\n");

	      try {
	    	  Connection con = this.getNewConnection();
	  	    Statement stmt =  con.createStatement();
	                  ResultSet	      rs2 = stmt.executeQuery(sql2);
	                  while (rs2.next()) {
	                  sb.append("(" + rs2.getString("arve").trim() + ") [" + rs2.getString("kuupaev").substring(0,10) + "] - " + rs2.getString("klient") + "  Ridu: " + rs2.getDouble("summa") + "\n");
	                  }
                       rs2.close();
                       stmt.close();
                       con.close();
	                  
	                  } catch (Exception e) {
	                      getParent().showError(e);
	                  }


	      return sb.toString();
	  }


       public NumberFormat getNF(){
         return NF;
       }


       /**
        *
        * @param aNF - the new value for NF
        */
       public void setNF(NumberFormat aNF){
         NF = aNF;
    }
       
  private   Vector debt = new Vector();
  private String subjectFilesTo = null;
    private NumberFormat NF = NumberFormat.getInstance();

	@Override
	public void PictureMaker() {
		makePictureCat();
		 System.exit(0);
		
	}
	
		
	  private void makePictureCat(){
	  	    
	    	
	    	String pictssou = parent.getProps().getProperty("pict.dir");
	  	    String pictspda = parent.getProps().getProperty("pictpda.dir");
	       
	  	 try {
         	  
              File f = new File(pictspda +"list.txt");
              if (f.exists())f.delete();
              //Kataloogi sisude kustutamine
          	 	 File res2 = new File (pictspda);
	             String[] ff2 = res2.list();
	         	 for(int i = 0;ff2.length>i;i++){
	             	(new File ( pictspda + ff2[i])).delete(); 
	             }
//	         	 Lõppes kustutamine 
	  		 
	  		 TreeMap prods = this.getProducts(null);

	         StringBuffer buf = new StringBuffer();
	         Iterator enume = prods.keySet().iterator();
	    
	         while (enume.hasNext()) {
	    	    	String asi = (String)enume.next();
	    	    	Product prod = (Product)prods.get(asi);
	    	    	String toode = prod.getID().trim();  
	               if(toode.length() > 0){
	                	
	    	   	  res2 = new File (pictssou);
	              ff2 = res2.list();
	             
	         	 for(int i = 0;ff2.length>i;i++){
	             	if( ff2[i].startsWith(toode)){
	               // System.out.println("pilt olemas " + ff2[i]);
	            	File in = new File ( pictssou + ff2[i]); 
	              	if(in.isFile()){
	              	File inpda = new File ( pictspda + prod.getID()+ ".jpg"); 
	                  	Converter.shrinkAndCopyFile(in,inpda,400);
                	    if(buf.toString().indexOf(prod.getID()+".jpg;"  + inpda.length()) == -1){
	                    		buf.append(prod.getID()+".jpg;"  + inpda.length() + "\n");
	                    	}
	                   }
	                 }
	               }
	             }
	    	
	                  
	                    	 
             }
	         try {
         		PrintWriter os = new PrintWriter(new FileWriter(pictspda + "list.txt", true));
         		os.write(buf.toString());
         		os.close();
         	  }catch (Exception ex) {
         		ex.printStackTrace();
         	  }
	  	 
	  	 } catch (Exception e) {
	    	    getParent().showError(e);
	    	}
	    
	  	 
	  	 
	  }
	    

	
	
	
}
